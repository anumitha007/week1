import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class PlagiarismDetector {

    // n-gram size (5-grams recommended)
    private final int N;

    // n-gram -> set of document IDs
    private final Map<String, Set<String>> nGramIndex;

    // documentId -> total n-gram count
    private final Map<String, Integer> documentNGramCount;

    public PlagiarismDetector(int n) {
        this.N = n;
        this.nGramIndex = new ConcurrentHashMap<>();
        this.documentNGramCount = new ConcurrentHashMap<>();
    }

    // ----------------------------------
    // Add Document to Database
    // ----------------------------------
    public void addDocument(String documentId, String content) {

        List<String> nGrams = generateNGrams(content);
        documentNGramCount.put(documentId, nGrams.size());

        for (String ngram : nGrams) {
            nGramIndex
                .computeIfAbsent(ngram, k -> ConcurrentHashMap.newKeySet())
                .add(documentId);
        }
    }

    // ----------------------------------
    // Analyze New Document
    // ----------------------------------
    public void analyzeDocument(String documentId, String content) {

        List<String> nGrams = generateNGrams(content);
        Map<String, Integer> matchCounts = new HashMap<>();

        for (String ngram : nGrams) {
            Set<String> docs = nGramIndex.get(ngram);

            if (docs != null) {
                for (String doc : docs) {
                    matchCounts.put(doc,
                            matchCounts.getOrDefault(doc, 0) + 1);
                }
            }
        }

        System.out.println("Extracted " + nGrams.size() + " n-grams");

        for (Map.Entry<String, Integer> entry : matchCounts.entrySet()) {
            String comparedDoc = entry.getKey();
            int matches = entry.getValue();

            double similarity =
                    (matches * 100.0) / nGrams.size();

            System.out.printf(
                "→ Found %d matching n-grams with \"%s\"%n",
                matches, comparedDoc);

            System.out.printf(
                "→ Similarity: %.2f%%%n",
                similarity);

            if (similarity > 60) {
                System.out.println("→ PLAGIARISM DETECTED");
            } else if (similarity > 15) {
                System.out.println("→ Suspicious");
            }
        }
    }

    // ----------------------------------
    // Generate N-Grams
    // ----------------------------------
    private List<String> generateNGrams(String content) {

        String[] words = content
                .toLowerCase()
                .replaceAll("[^a-z0-9 ]", "")
                .split("\\s+");

        List<String> nGrams = new ArrayList<>();

        for (int i = 0; i <= words.length - N; i++) {
            StringBuilder sb = new StringBuilder();

            for (int j = 0; j < N; j++) {
                sb.append(words[i + j]).append(" ");
            }

            nGrams.add(sb.toString().trim());
        }

        return nGrams;
    }

    // ----------------------------------
    // Get Most Similar Documents
    // ----------------------------------
    public List<Map.Entry<String, Integer>> getMostSimilar(
            String content) {

        List<String> nGrams = generateNGrams(content);
        Map<String, Integer> matchCounts = new HashMap<>();

        for (String ngram : nGrams) {
            Set<String> docs = nGramIndex.get(ngram);

            if (docs != null) {
                for (String doc : docs) {
                    matchCounts.put(doc,
                            matchCounts.getOrDefault(doc, 0) + 1);
                }
            }
        }

        List<Map.Entry<String, Integer>> sorted =
                new ArrayList<>(matchCounts.entrySet());

        sorted.sort((a, b) -> b.getValue() - a.getValue());

        return sorted;
    }

    // ----------------------------------
    // MAIN METHOD (Demo)
    // ----------------------------------
    public static void main(String[] args) {

        PlagiarismDetector detector = new PlagiarismDetector(5);

        String essay1 = "Artificial intelligence is transforming the world "
                + "through machine learning and data science applications.";

        String essay2 = "Machine learning and data science applications "
                + "are transforming the world with artificial intelligence.";

        String essay3 = "The quick brown fox jumps over the lazy dog.";

        detector.addDocument("essay_089.txt", essay1);
        detector.addDocument("essay_092.txt", essay2);
        detector.addDocument("essay_001.txt", essay3);

        String newEssay =
                "Artificial intelligence is transforming the world "
                        + "through machine learning and data science applications.";

        detector.analyzeDocument("essay_123.txt", newEssay);

        System.out.println("\nMost Similar Documents:");
        List<Map.Entry<String, Integer>> results =
                detector.getMostSimilar(newEssay);

        for (Map.Entry<String, Integer> entry : results) {
            System.out.println(entry.getKey() +
                    " → Matches: " + entry.getValue());
        }
    }
}

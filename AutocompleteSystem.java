import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class AutocompleteSystem {

    // Global frequency map
    private final Map<String, Integer> queryFrequency = new ConcurrentHashMap<>();

    // Trie root
    private final TrieNode root = new TrieNode();

    private static final int TOP_K = 10;

    // -----------------------------
    // Insert or Update Query
    // -----------------------------
    public void updateFrequency(String query) {
        queryFrequency.put(query,
                queryFrequency.getOrDefault(query, 0) + 1);

        insertIntoTrie(query);
    }

    // -----------------------------
    // Insert Query into Trie
    // -----------------------------
    private void insertIntoTrie(String query) {

        TrieNode node = root;

        for (char c : query.toCharArray()) {
            node.children.putIfAbsent(c, new TrieNode());
            node = node.children.get(c);

            updateTopQueries(node, query);
        }

        node.isEndOfQuery = true;
    }

    // -----------------------------
    // Maintain Top 10 per Prefix
    // -----------------------------
    private void updateTopQueries(TrieNode node, String query) {

        if (!node.topQueries.contains(query)) {
            node.topQueries.add(query);
        }

        node.topQueries.sort((a, b) ->
                queryFrequency.get(b) - queryFrequency.get(a));

        if (node.topQueries.size() > TOP_K) {
            node.topQueries.remove(node.topQueries.size() - 1);
        }
    }

    // -----------------------------
    // Search by Prefix
    // -----------------------------
    public List<String> search(String prefix) {

        TrieNode node = root;

        for (char c : prefix.toCharArray()) {
            if (!node.children.containsKey(c)) {
                return Collections.emptyList();
            }
            node = node.children.get(c);
        }

        return node.topQueries;
    }

    // -----------------------------
    // Typo Handling (Simple Edit Distance 1)
    // -----------------------------
    public List<String> searchWithCorrection(String prefix) {

        List<String> results = search(prefix);

        if (!results.isEmpty()) {
            return results;
        }

        // Try removing one character (simple typo fix)
        for (int i = 0; i < prefix.length(); i++) {
            String modified =
                    prefix.substring(0, i) +
                    prefix.substring(i + 1);

            results = search(modified);
            if (!results.isEmpty()) {
                return results;
            }
        }

        return Collections.emptyList();
    }

    // -----------------------------
    // Trie Node
    // -----------------------------
    private static class TrieNode {
        Map<Character, TrieNode> children = new HashMap<>();
        List<String> topQueries = new ArrayList<>();
        boolean isEndOfQuery = false;
    }

    // -----------------------------
    // Demo Main
    // -----------------------------
    public static void main(String[] args) {

        AutocompleteSystem system = new AutocompleteSystem();

        system.updateFrequency("java tutorial");
        system.updateFrequency("javascript");
        system.updateFrequency("java download");
        system.updateFrequency("java 21 features");
        system.updateFrequency("java tutorial");
        system.updateFrequency("java tutorial");

        System.out.println("Search 'jav':");
        List<String> results = system.search("jav");

        for (String r : results) {
            System.out.println(r + " (" + system.queryFrequency.get(r) + ")");
        }

        System.out.println("\nSearch with typo 'jvaa':");
        System.out.println(system.searchWithCorrection("jvaa"));
    }
}

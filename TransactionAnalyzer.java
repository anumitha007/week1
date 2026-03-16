import java.util.*;
import java.util.stream.Collectors;

public class TransactionAnalyzer {

    private final List<Transaction> transactions;

    public TransactionAnalyzer(List<Transaction> transactions) {
        this.transactions = transactions;
    }

    // --------------------------------------
    // 1️⃣ Classic Two-Sum: Find pairs that sum to target
    // --------------------------------------
    public List<List<Transaction>> findTwoSum(double target) {
        Map<Double, Transaction> complementMap = new HashMap<>();
        List<List<Transaction>> result = new ArrayList<>();

        for (Transaction t : transactions) {
            double complement = target - t.amount;
            if (complementMap.containsKey(complement)) {
                result.add(Arrays.asList(complementMap.get(complement), t));
            }
            complementMap.put(t.amount, t);
        }

        return result;
    }

    // --------------------------------------
    // 2️⃣ Two-Sum Within Time Window (e.g., 1 hour)
    // --------------------------------------
    public List<List<Transaction>> findTwoSumWithinTime(double target, long windowMinutes) {
        Map<Double, List<Transaction>> amountMap = new HashMap<>();
        List<List<Transaction>> result = new ArrayList<>();

        for (Transaction t : transactions) {
            double complement = target - t.amount;
            if (amountMap.containsKey(complement)) {
                for (Transaction c : amountMap.get(complement)) {
                    long minutesDiff = Math.abs(java.time.Duration.between(c.timestamp, t.timestamp).toMinutes());
                    if (minutesDiff <= windowMinutes) {
                        result.add(Arrays.asList(c, t));
                    }
                }
            }
            amountMap.computeIfAbsent(t.amount, k -> new ArrayList<>()).add(t);
        }

        return result;
    }

    // --------------------------------------
    // 3️⃣ Duplicate Detection: Same amount & merchant, different accounts
    // --------------------------------------
    public Map<String, List<Transaction>> detectDuplicates() {
        Map<String, List<Transaction>> duplicates = new HashMap<>();

        for (Transaction t : transactions) {
            String key = t.merchant + "|" + t.amount;
            duplicates.computeIfAbsent(key, k -> new ArrayList<>()).add(t);
        }

        // Filter only those with more than 1 account
        return duplicates.entrySet().stream()
                .filter(e -> e.getValue().stream().map(tr -> tr.account).distinct().count() > 1)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    // --------------------------------------
    // 4️⃣ K-Sum: Find K transactions that sum to target (recursive)
    // --------------------------------------
    public List<List<Transaction>> findKSum(int k, double target) {
        List<List<Transaction>> result = new ArrayList<>();
        findKSumHelper(transactions, k, target, 0, new ArrayList<>(), result);
        return result;
    }

    private void findKSumHelper(List<Transaction> txs, int k, double target, int start,
                                List<Transaction> path, List<List<Transaction>> result) {
        if (k == 2) {
            // Two-sum base case
            Map<Double, Transaction> map = new HashMap<>();
            for (int i = start; i < txs.size(); i++) {
                Transaction t = txs.get(i);
                double complement = target - t.amount;
                if (map.containsKey(complement)) {
                    List<Transaction> combination = new ArrayList<>(path);
                    combination.add(map.get(complement));
                    combination.add(t);
                    result.add(combination);
                }
                map.put(t.amount, t);
            }
            return;
        }

        for (int i = start; i < txs.size(); i++) {
            Transaction t = txs.get(i);
            path.add(t);
            findKSumHelper(txs, k - 1, target - t.amount, i + 1, path, result);
            path.remove(path.size() - 1);
        }
    }

}

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class UsernameAvailabilityService {

    // Stores username -> userId
    private final ConcurrentHashMap<String, Long> usernameToUserId;

    // Stores username -> attempt count
    private final ConcurrentHashMap<String, AtomicInteger> usernameAttempts;

    // Tracks most attempted username efficiently
    private volatile String mostAttemptedUsername;
    private volatile int maxAttempts;

    public UsernameAvailabilityService() {
        usernameToUserId = new ConcurrentHashMap<>();
        usernameAttempts = new ConcurrentHashMap<>();
        mostAttemptedUsername = null;
        maxAttempts = 0;
    }

    // ---------------------------
    // 1. Check Availability
    // ---------------------------
    public boolean checkAvailability(String username) {
        incrementAttempt(username);
        return !usernameToUserId.containsKey(username);
    }

    // ---------------------------
    // 2. Register Username
    // ---------------------------
    public boolean registerUsername(String username, long userId) {
        // Atomic operation to prevent race condition
        return usernameToUserId.putIfAbsent(username, userId) == null;
    }

    // ---------------------------
    // 3. Suggest Alternatives
    // ---------------------------
    public List<String> suggestAlternatives(String username) {
        List<String> suggestions = new ArrayList<>();
        int counter = 1;

        while (suggestions.size() < 3) {
            String suggestion = username + counter;
            if (!usernameToUserId.containsKey(suggestion)) {
                suggestions.add(suggestion);
            }
            counter++;
        }

        // Also try replacing underscore with dot
        if (username.contains("_")) {
            String modified = username.replace("_", ".");
            if (!usernameToUserId.containsKey(modified)) {
                suggestions.add(modified);
            }
        }

        return suggestions;
    }

    // ---------------------------
    // 4. Get Most Attempted Username
    // ---------------------------
    public String getMostAttempted() {
        return mostAttemptedUsername;
    }

    // ---------------------------
    // Internal: Increment Attempt Counter
    // ---------------------------
    private void incrementAttempt(String username) {
        usernameAttempts.putIfAbsent(username, new AtomicInteger(0));
        int count = usernameAttempts.get(username).incrementAndGet();

        synchronized (this) {
            if (count > maxAttempts) {
                maxAttempts = count;
                mostAttemptedUsername = username;
            }
        }
    }

    // ---------------------------
    // Utility: Print All Users
    // ---------------------------
    public void printAllUsers() {
        usernameToUserId.forEach((k, v) ->
                System.out.println("Username: " + k + ", UserId: " + v));
    }

    // ---------------------------
    // MAIN METHOD (Demo)
    // ---------------------------
    public static void main(String[] args) {
        UsernameAvailabilityService service = new UsernameAvailabilityService();

        // Pre-register some users
        service.registerUsername("john_doe", 1L);
        service.registerUsername("admin", 2L);
        service.registerUsername("alex", 3L);

        // Check availability
        System.out.println("john_doe available? " +
                service.checkAvailability("john_doe")); // false

        System.out.println("jane_smith available? " +
                service.checkAvailability("jane_smith")); // true

        // Suggestions
        System.out.println("Suggestions for john_doe: " +
                service.suggestAlternatives("john_doe"));

        // Simulate multiple attempts
        for (int i = 0; i < 10543; i++) {
            service.checkAvailability("admin");
        }

        System.out.println("Most Attempted Username: " +
                service.getMostAttempted());

        service.printAllUsers();
    }
}

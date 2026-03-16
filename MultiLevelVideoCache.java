import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

public class MultiLevelVideoCache {

    // -------------------
    // L1 Cache (Memory, LinkedHashMap for LRU)
    // -------------------
    private final int L1_CAPACITY = 10000;
    private final LinkedHashMap<String, VideoData> L1_CACHE = new LinkedHashMap<>(L1_CAPACITY, 0.75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, VideoData> eldest) {
            return size() > L1_CAPACITY;
        }
    };

    // -------------------
    // L2 Cache (SSD-backed, simple HashMap + LRU eviction)
    // -------------------
    private final int L2_CAPACITY = 100000;
    private final HashMap<String, L2Entry> L2_CACHE = new HashMap<>();
    private final LinkedList<String> L2_LRU = new LinkedList<>();

    private final int L2_PROMOTION_THRESHOLD = 3; // Promote to L1 after 3 accesses

    // -------------------
    // L3 Database Simulation
    // -------------------
    private final HashMap<String, VideoData> DATABASE = new HashMap<>();

    // -------------------
    // Stats
    // -------------------
    private AtomicLong L1_HITS = new AtomicLong(0);
    private AtomicLong L1_MISSES = new AtomicLong(0);
    private AtomicLong L2_HITS = new AtomicLong(0);
    private AtomicLong L2_MISSES = new AtomicLong(0);
    private AtomicLong L3_HITS = new AtomicLong(0);

    private AtomicLong TOTAL_REQUESTS = new AtomicLong(0);

    // -------------------
    // Video Data Class
    // -------------------
    static class VideoData {
        String videoId;
        String content; // Placeholder for actual video data

        public VideoData(String videoId, String content) {
            this.videoId = videoId;
            this.content = content;
        }
    }

    // -------------------
    // L2 Entry
    // -------------------
    static class L2Entry {
        VideoData data;
        int accessCount;

        public L2Entry(VideoData data) {
            this.data = data;
            this.accessCount = 1;
        }
    }

    // -------------------
    // Initialize DB
    // -------------------
    public void addToDatabase(String videoId, String content) {
        DATABASE.put(videoId, new VideoData(videoId, content));
    }

    // -------------------
    // Get Video (multi-level)
    // -------------------
    public VideoData getVideo(String videoId) {
        TOTAL_REQUESTS.incrementAndGet();

        // --- L1 Cache Check ---
        synchronized (L1_CACHE) {
            if (L1_CACHE.containsKey(videoId)) {
                L1_HITS.incrementAndGet();
                return L1_CACHE.get(videoId);
            } else {
                L1_MISSES.incrementAndGet();
            }
        }

        // --- L2 Cache Check ---
        if (L2_CACHE.containsKey(videoId)) {
            L2_HITS.incrementAndGet();
            L2Entry entry = L2_CACHE.get(videoId);
            entry.accessCount++;
            // Promote to L1 if threshold reached
            if (entry.accessCount >= L2_PROMOTION_THRESHOLD) {
                synchronized (L1_CACHE) {
                    L1_CACHE.put(videoId, entry.data);
                }
            }
            updateL2LRU(videoId);
            return entry.data;
        } else {
            L2_MISSES.incrementAndGet();
        }

        // --- L3 Database ---
        if (DATABASE.containsKey(videoId)) {
            L3_HITS.incrementAndGet();
            VideoData data = DATABASE.get(videoId);
            // Add to L2
            addToL2Cache(videoId, data);
            return data;
        }

        // Video not found
        return null;
    }

    // -------------------
    // Add to L2 Cache
    // -------------------
    private void addToL2Cache(String videoId, VideoData data) {
        if (L2_CACHE.size() >= L2_CAPACITY) {
            // Evict LRU
            String oldest = L2_LRU.removeFirst();
            L2_CACHE.remove(oldest);
        }
        L2_CACHE.put(videoId, new L2Entry(data));
        L2_LRU.addLast(videoId);
    }

    private void updateL2LRU(String videoId) {
        L2_LRU.remove(videoId);
        L2_LRU.addLast(videoId);
    }

    // -------------------
    // Cache Statistics
    // -------------------
    public void printStatistics() {
        long total = TOTAL_REQUESTS.get();
        double l1HitRate = total == 0 ? 0 : L1_HITS.get() * 100.0 / total;
        double l2HitRate = total == 0 ? 0 : L2_HITS.get() * 100.0 / total;
        double l3HitRate = total == 0 ? 0 : L3_HITS.get() * 100.0 / total;

        System.out.println("\n---- Cache Statistics ----");
        System.out.printf("L1: Hit Rate %.2f%%\n", l1HitRate);
        System.out.printf("L2: Hit Rate %.2f%%\n", l2HitRate);
        System.out.printf("L3: Hit Rate %.2f%%\n", l3HitRate);
        System.out.printf("Overall Hit Rate: %.2f%%\n", l1HitRate + l2HitRate + l3HitRate);
        System.out.println("---------------------------\n");
    }

    // -------------------
    // Invalidate Cache Entry
    // -------------------
    public void invalidate(String videoId) {
        synchronized (L1_CACHE) { L1_CACHE.remove(videoId); }
        L2_CACHE.remove(videoId);
        // Database update assumed outside
    }

    // -------------------
    // MAIN Simulation
    // -------------------
    public static void main(String[] args) {

        MultiLevelVideoCache cache = new MultiLevelVideoCache();

        // Populate DB
        for (int i = 1; i <= 20; i++) {
            cache.addToDatabase("video_" + i, "content_" + i);
        }

        // Access some videos
        cache.getVideo("video_1");  // L1 MISS → L2 MISS → L3 HIT
        cache.getVideo("video_1");  // L1 MISS → L2 HIT
        cache.getVideo("video_1");  // L1 MISS → L2 HIT → Promote to L1
        cache.getVideo("video_1");  // L1 HIT

        cache.getVideo("video_5");  // L3 HIT
        cache.getVideo("video_10"); // L3 HIT
        cache.getVideo("video_15"); // L3 HIT

        cache.printStatistics();
    }
}

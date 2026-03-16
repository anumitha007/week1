import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class DNSCache {

    private final int maxSize;

    // Main storage (O(1) lookup)
    private final ConcurrentHashMap<String, DNSEntry> cache;

    // LRU tracking (access-order)
    private final LinkedHashMap<String, DNSEntry> lruMap;

    // Metrics
    private final AtomicLong hits = new AtomicLong(0);
    private final AtomicLong misses = new AtomicLong(0);
    private final AtomicLong totalLookupTime = new AtomicLong(0);

    private final ScheduledExecutorService cleaner;

    public DNSCache(int maxSize) {
        this.maxSize = maxSize;
        this.cache = new ConcurrentHashMap<>();

        this.lruMap = new LinkedHashMap<>(16, 0.75f, true);

        this.cleaner = Executors.newSingleThreadScheduledExecutor();
        startCleanupTask();
    }

    // ---------------------------------------
    // Resolve Domain
    // ---------------------------------------
    public String resolve(String domain) {
        long start = System.nanoTime();

        DNSEntry entry = cache.get(domain);

        if (entry != null && !entry.isExpired()) {
            hits.incrementAndGet();
            updateLRU(domain, entry);

            recordLookupTime(start);
            return "Cache HIT → " + entry.ipAddress;
        }

        misses.incrementAndGet();

        // Cache expired entry removal
        if (entry != null && entry.isExpired()) {
            remove(domain);
        }

        // Simulate upstream DNS call
        DNSEntry newEntry = queryUpstreamDNS(domain);

        put(domain, newEntry);

        recordLookupTime(start);
        return "Cache MISS → " + newEntry.ipAddress;
    }

    // ---------------------------------------
    // Put entry in cache
    // ---------------------------------------
    private synchronized void put(String domain, DNSEntry entry) {

        if (cache.size() >= maxSize) {
            evictLRU();
        }

        cache.put(domain, entry);
        lruMap.put(domain, entry);
    }

    // ---------------------------------------
    // Remove entry
    // ---------------------------------------
    private synchronized void remove(String domain) {
        cache.remove(domain);
        lruMap.remove(domain);
    }

    // ---------------------------------------
    // LRU Eviction
    // ---------------------------------------
    private void evictLRU() {
        Iterator<Map.Entry<String, DNSEntry>> it = lruMap.entrySet().iterator();
        if (it.hasNext()) {
            String eldestKey = it.next().getKey();
            it.remove();
            cache.remove(eldestKey);
        }
    }

    // ---------------------------------------
    // Update LRU Access Order
    // ---------------------------------------
    private synchronized void updateLRU(String domain, DNSEntry entry) {
        lruMap.get(domain); // access updates order
    }

    // ---------------------------------------
    // Simulate Upstream DNS Query
    // ---------------------------------------
    private DNSEntry queryUpstreamDNS(String domain) {
        try {
            Thread.sleep(100); // simulate 100ms latency
        } catch (InterruptedException ignored) {}

        String fakeIp = "172.217." + new Random().nextInt(255) + "." + new Random().nextInt(255);
        int ttl = 300; // 300 seconds

        return new DNSEntry(domain, fakeIp, ttl);
    }

    // ---------------------------------------
    // Cleanup Expired Entries (Background)
    // ---------------------------

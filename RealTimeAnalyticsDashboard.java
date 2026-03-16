import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class RealTimeAnalyticsDashboard {

    // Page URL -> total visits
    private final ConcurrentHashMap<String, AtomicLong> pageVisitCounts = new ConcurrentHashMap<>();

    // Page URL -> unique userIds
    private final ConcurrentHashMap<String, Set<String>> uniqueVisitorsPerPage = new ConcurrentHashMap<>();

    // Traffic source -> total visits
    private final ConcurrentHashMap<String, AtomicLong> trafficSourceCounts = new ConcurrentHashMap<>();

    // Metrics
    private final AtomicLong totalEvents = new AtomicLong(0);

    // Scheduler for dashboard refresh
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    public RealTimeAnalyticsDashboard() {
        scheduler.scheduleAtFixedRate(this::printDashboard, 5, 5, TimeUnit.SECONDS);
    }

    // ---------------------------------------
    // Process Incoming Page View Event
    // ---------------------------------------
    public void processEvent(PageViewEvent event) {

        totalEvents.incrementAndGet();

        // Update page visit count
        pageVisitCounts
                .computeIfAbsent(event.url, k -> new AtomicLong(0))
                .incrementAndGet();

        // Update unique visitors
        uniqueVisitorsPerPage
                .computeIfAbsent(event.url, k -> ConcurrentHashMap.newKeySet())
                .add(event.userId);

        // Update traffic source count
        trafficSourceCounts
                .computeIfAbsent(event.source, k -> new AtomicLong(0))
                .incrementAndGet();
    }

    // ---------------------------------------
    // Get Top 10 Pages
    // ---------------------------------------
    private List<PageStats> getTopPages() {

        PriorityQueue<PageStats> minHeap = new PriorityQueue<>(Comparator.comparingLong(p -> p.visitCount));

        for (Map.Entry<String, AtomicLong> entry : pageVisitCounts.entrySet()) {

            String url = entry.getKey();
            long visits = entry.getValue().get();
            long unique = uniqueVisitorsPerPage.get(url).size();

            PageStats stats = new PageStats(url, visits, unique);

            if (minHeap.size() < 10) {
                minHeap.add(stats);
            } else if (visits > minHeap.peek().visitCount) {
                minHeap.poll();
                minHeap.add(stats);
            }
        }

        List<PageStats> result = new ArrayList<>(minHeap);
        result.sort((a, b) -> Long.compare(b.visitCount, a.visitCount));
        return result;
    }

    // ---------------------------------------
    // Print Dashboard
    // ---------------------------------------
    private void printDashboard() {

        System.out.println("\n====== REAL-TIME DASHBOARD ======");

        List<PageStats> topPages = getTopPages();

        System.out.println("Top Pages:");
        int rank = 1;
        for (PageStats stats : topPages) {
            System.out.println(rank++ + ". " + stats.url +
                    " - " + stats.visitCount +
                    " views (" + stats.uniqueVisitors + " unique)");
        }

        System.out.println("\nTraffic Sources:");

        long total = totalEvents.get();
        for (Map.Entry<String, AtomicLong> entry : trafficSourceCounts.entrySet()) {
            double percent = (entry.getValue().get() * 100.0) / total;
            System.out.printf("%s: %.2f%%\n", entry.getKey(), percent);
        }

        System.out.println("=================================\n");
    }

    // ---------------------------------------
    // Event Class
    // ---------------------------------------
    static class PageViewEvent {
        String url;
        String userId;
        String source;

        public PageViewEvent(String url, String userId, String source) {
            this.url = url;
            this.userId = userId;
            this.source = source;
        }
    }

    // ---------------------------------------
    // Page Stats Class
    // ---------------------------------------
    static class PageStats {
        String url;
        long visitCount;
        long uniqueVisitors;

        public PageStats(String url, long visitCount, long uniqueVisitors) {
            this.url = url;
            this.visitCount = visitCount;
            this.uniqueVisitors = uniqueVisitors;
        }
    }

    // ---------------------------------------
    // Simulation (Main Method)
    // ---------------------------------------
    public static void main(String[] args) throws InterruptedException {

        RealTimeAnalyticsDashboard dashboard = new RealTimeAnalyticsDashboard();

        ExecutorService executor = Executors.newFixedThreadPool(10);

        String[] urls = {
                "/article/breaking-news",
                "/sports/championship",
                "/tech/ai-update",
                "/finance/market-crash"
        };

        String[] sources = {"google", "facebook", "direct", "twitter"};

        Random random = new Random();

        // Simulate continuous traffic
        for (int i = 0; i < 5000; i++) {

            executor.submit(() -> {
                String url = urls[random.nextInt(urls.length)];
                String source = sources[random.nextInt(sources.length)];
                String userId = "user_" + random.nextInt(2000);

                dashboard.processEvent(
                        new PageViewEvent(url, userId, source)
                );
            });
        }

        executor.shutdown();
        executor.awaitTermination(20, TimeUnit.SECONDS);
    }
}

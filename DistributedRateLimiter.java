import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class DistributedRateLimiter {

    // Map clientId -> TokenBucket
    private final ConcurrentHashMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();

    // Rate limit configuration
    private static final long MAX_TOKENS = 1000;
    private static final long REFILL_PERIOD_SECONDS = 3600; // 1 hour
    private static final double REFILL_RATE = (double) MAX_TOKENS / REFILL_PERIOD_SECONDS;

    // ------------------------------------------
    // Check Rate Limit
    // ------------------------------------------
    public RateLimitResponse checkRateLimit(String clientId) {

        TokenBucket bucket = buckets.computeIfAbsent(clientId,
                id -> new TokenBucket(MAX_TOKENS, REFILL_RATE));

        return bucket.tryConsume(1);
    }

    // ------------------------------------------
    // Get Rate Limit Status
    // ------------------------------------------
    public RateLimitStatus getRateLimitStatus(String clientId) {

        TokenBucket bucket = buckets.get(clientId);
        if (bucket == null) {
            return new RateLimitStatus(0, MAX_TOKENS, 0);
        }

        bucket.refill();

        long used = MAX_TOKENS - bucket.tokens.get();
        long resetSeconds = bucket.getSecondsUntilFull();

        return new RateLimitStatus(used, MAX_TOKENS, resetSeconds);
    }

    // ------------------------------------------
    // Token Bucket Class
    // ------------------------------------------
    static class TokenBucket {

        private final long maxTokens;
        private final double refillRatePerSecond;

        private final AtomicLong tokens;
        private final AtomicLong lastRefillTimestamp;

        public TokenBucket(long maxTokens, double refillRatePerSecond) {
            this.maxTokens = maxTokens;
            this.refillRatePerSecond = refillRatePerSecond;
            this.tokens = new AtomicLong(maxTokens);
            this.lastRefillTimestamp = new AtomicLong(currentTime());
        }

        public RateLimitResponse tryConsume(long requestedTokens) {
            refill();

            while (true) {
                long currentTokens = tokens.get();

                if (currentTokens < requestedTokens) {
                    long retryAfter = getSecondsUntilNextToken();
                    return new RateLimitResponse(false, currentTokens, retryAfter);
                }

                if (tokens.compareAndSet(currentTokens, currentTokens - requestedTokens)) {
                    return new RateLimitResponse(true,
                            currentTokens - requestedTokens,
                            0);
                }
            }
        }

        private void refill() {
            long now = currentTime();
            long lastRefill = lastRefillTimestamp.get();

            long elapsedSeconds = now - lastRefill;
            if (elapsedSeconds <= 0) return;

            long tokensToAdd = (long) (elapsedSeconds * refillRatePerSecond);

            if (tokensToAdd > 0) {
                long newTokens = Math.min(maxTokens,
                        tokens.get() + tokensToAdd);

                tokens.set(newTokens);
                lastRefillTimestamp.set(now);
            }
        }

        public long getSecondsUntilNextToken() {
            return (long) Math.ceil(1.0 / refillRatePerSecond);
        }

        public long getSecondsUntilFull() {
            long missingTokens = maxTokens - tokens.get();
            return (long) Math.ceil(missingTokens / refillRatePerSecond);
        }

        private static long currentTime() {
            return System.currentTimeMillis() / 1000;
        }
    }

    // ------------------------------------------
    // Response Classes
    // ------------------------------------------
    static class RateLimitResponse {
        boolean allowed;
        long remainingTokens;
        long retryAfterSeconds;

        public RateLimitResponse(boolean allowed,
                                 long remainingTokens,
                                 long retryAfterSeconds) {
            this.allowed = allowed;
            this.remainingTokens = remainingTokens;
            this.retryAfterSeconds = retryAfterSeconds;
        }

        @Override
        public String toString() {
            if (allowed) {
                return "Allowed (" + remainingTokens + " requests remaining)";
            } else {
                return "Denied (0 remaining, retry after "
                        + retryAfterSeconds + "s)";
            }
        }
    }

    static class RateLimitStatus {
        long used;
        long limit;
        long resetInSeconds;

        public RateLimitStatus(long used, long limit, long resetInSeconds) {
            this.used = used;
            this.limit = limit;
            this.resetInSeconds = resetInSeconds;
        }

        @Override
        public String toString() {
            return "{used: " + used +
                    ", limit: " + limit +
                    ", resetIn: " + resetInSeconds + "s}";
        }
    }

    // ------------------------------------------
    // Simulation
    // ------------------------------------------
    public static void main(String[] args) {

        DistributedRateLimiter limiter = new DistributedRateLimiter();
        String client = "abc123";

        for (int i = 0; i < 1005; i++) {
            RateLimitResponse response =
                    limiter.checkRateLimit(client);

            System.out.println(response);
        }

        System.out.println(
                limiter.getRateLimitStatus(client)
        );
    }
}

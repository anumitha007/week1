import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class FlashSaleInventoryManager {

    // Map of productId -> ProductInventory
    private final ConcurrentHashMap<String, ProductInventory> inventoryMap;

    public FlashSaleInventoryManager() {
        inventoryMap = new ConcurrentHashMap<>();
    }

    // ----------------------------------
    // Add Product (Initialize Stock)
    // ----------------------------------
    public void addProduct(String productId, int stock) {
        inventoryMap.put(productId, new ProductInventory(stock));
    }

    // ----------------------------------
    // Check Stock (O(1))
    // ----------------------------------
    public int checkStock(String productId) {
        ProductInventory product = inventoryMap.get(productId);
        if (product == null) return 0;
        return product.getStock();
    }

    // ----------------------------------
    // Purchase Item (O(1))
    // ----------------------------------
    public String purchaseItem(String productId, long userId) {

        ProductInventory product = inventoryMap.get(productId);

        if (product == null) {
            return "Product does not exist";
        }

        while (true) {
            int currentStock = product.stock.get();

            if (currentStock > 0) {
                // Try atomic decrement
                if (product.stock.compareAndSet(currentStock, currentStock - 1)) {
                    return "Success! Remaining stock: " + (currentStock - 1);
                }
            } else {
                // Add to waiting list
                product.waitingList.add(userId);
                int position = product.waitingList.size();
                return "Out of stock. Added to waiting list. Position #" + position;
            }
        }
    }

    // ----------------------------------
    // Get Waiting List Size
    // ----------------------------------
    public int getWaitingListSize(String productId) {
        ProductInventory product = inventoryMap.get(productId);
        if (product == null) return 0;
        return product.waitingList.size();
    }

    // ----------------------------------
    // Restock Product
    // ----------------------------------
    public void restock(String productId, int quantity) {
        ProductInventory product = inventoryMap.get(productId);
        if (product == null) return;

        product.stock.addAndGet(quantity);

        // Fulfill waiting list if possible
        while (product.stock.get() > 0 && !product.waitingList.isEmpty()) {
            Long userId = product.waitingList.poll();
            if (userId != null) {
                product.stock.decrementAndGet();
                System.out.println("Notified user " + userId + " - item allocated.");
            }
        }
    }

    // ----------------------------------
    // Inner Product Class
    // ----------------------------------
    private static class ProductInventory {
        AtomicInteger stock;
        ConcurrentLinkedQueue<Long> waitingList;

        public ProductInventory(int stock) {
            this.stock = new AtomicInteger(stock);
            this.waitingList = new ConcurrentLinkedQueue<>();
        }

        public int getStock() {
            return stock.get();
        }
    }

    // ----------------------------------
    // MAIN METHOD (Simulation)
    // ----------------------------------
    public static void main(String[] args) throws InterruptedException {

        FlashSaleInventoryManager manager = new FlashSaleInventoryManager();

        String productId = "IPHONE15_256GB";
        manager.addProduct(productId, 100);

        System.out.println("Initial Stock: " + manager.checkStock(productId));

        // Simulate 105 concurrent users
        ExecutorService executor = Executors.newFixedThreadPool(20);

        for (int i = 1; i <= 105; i++) {
            long userId = i;
            executor.submit(() -> {
                String result = manager.purchaseItem(productId, userId);
                System.out.println("User " + userId + ": " + result);
            });
        }

        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        System.out.println("Final Stock: " + manager.checkStock(productId));
        System.out.println("Waiting List Size: " + manager.getWaitingListSize(productId));
    }
}

import java.time.*;

public class ParkingLotOpenAddressing {

    private static final int DEFAULT_CAPACITY = 500;
    private final ParkingSpot[] table;
    private final int capacity;

    private int size = 0;
    private long totalProbes = 0;
    private long totalParks = 0;

    // Hourly entry tracking for peak hour
    private final int[] hourlyEntries = new int[24];

    public ParkingLotOpenAddressing() {
        this.capacity = DEFAULT_CAPACITY;
        this.table = new ParkingSpot[capacity];

        for (int i = 0; i < capacity; i++) {
            table[i] = new ParkingSpot();
        }
    }

    // -------------------------------
    // Hash Function
    // -------------------------------
    private int hash(String licensePlate) {
        return Math.abs(licensePlate.hashCode()) % capacity;
    }

    // -------------------------------
    // Park Vehicle (Linear Probing)
    // -------------------------------
    public String parkVehicle(String licensePlate) {

        if (size >= capacity * 0.9) {
            return "Parking lot almost full!";
        }

        int index = hash(licensePlate);
        int probes = 0;

        while (probes < capacity) {

            int currentIndex = (index + probes) % capacity;
            ParkingSpot spot = table[currentIndex];

            if (spot.status == SpotStatus.EMPTY || spot.status == SpotStatus.DELETED) {

                spot.licensePlate = licensePlate;
                spot.entryTime = System.currentTimeMillis();
                spot.status = SpotStatus.OCCUPIED;

                size++;
                totalProbes += probes;
                totalParks++;

                int hour = LocalDateTime.now().getHour();
                hourlyEntries[hour]++;

                return "Assigned spot #" + currentIndex + " (" + probes + " probes)";
            }

            probes++;
        }

        return "Parking Full!";
    }

    // -------------------------------
    // Exit Vehicle
    // -------------------------------
    public String exitVehicle(String licensePlate) {

        int index = hash(licensePlate);
        int probes = 0;

        while (probes < capacity) {

            int currentIndex = (index + probes) % capacity;
            ParkingSpot spot = table[currentIndex];

            if (spot.status == SpotStatus.EMPTY) {
                return "Vehicle not found.";
            }

            if (spot.status == SpotStatus.OCCUPIED &&
                spot.licensePlate.equals(licensePlate)) {

                long durationMillis = System.currentTimeMillis() - spot.entryTime;
                double hours = durationMillis / (1000.0 * 60 * 60);

                double fee = calculateFee(hours);

                spot.status = SpotStatus.DELETED;
                spot.licensePlate = null;
                size--;

                return "Spot #" + currentIndex +
                        " freed, Duration: " +
                        String.format("%.2f", hours) +
                        " hrs, Fee: $" +
                        String.format("%.2f", fee);
            }

            probes++;
        }

        return "Vehicle not found.";
    }

    // -------------------------------
    // Fee Calculation ($5 per hour)
    // -------------------------------
    private double calculateFee(double hours) {
        return Math.ceil(hours) * 5.0;
    }

    // -------------------------------
    // Get Statistics
    // -------------------------------
    public void getStatistics() {

        double occupancy = (size * 100.0) / capacity;
        double avgProbes = totalParks == 0 ? 0 : (double) totalProbes / totalParks;

        int peakHour = 0;
        int maxEntries = 0;

        for (int i = 0; i < 24; i++) {
            if (hourlyEntries[i] > maxEntries) {
                maxEntries = hourlyEntries[i];
                peakHour = i;
            }
        }

        System.out.println("\n------ Parking Statistics ------");
        System.out.println("Occupancy: " + String.format("%.2f", occupancy) + "%");
        System.out.println("Average Probes: " + String.format("%.2f", avgProbes));
        System.out.println("Peak Hour: " + peakHour + ":00 - " + (peakHour + 1) + ":00");
        System.out.println("--------------------------------\n");
    }

    // -------------------------------
    // Spot Status Enum
    // -------------------------------
    enum SpotStatus {
        EMPTY,
        OCCUPIED,
        DELETED
    }

    // -------------------------------
    // Parking Spot Class
    // -------------------------------
    static class ParkingSpot {
        String licensePlate;
        long entryTime;
        SpotStatus status = SpotStatus.EMPTY;
    }

    // -------------------------------
    // MAIN METHOD
    // -------------------------------
    public static void main(String[] args) throws InterruptedException {

        ParkingLotOpenAddressing parkingLot = new ParkingLotOpenAddressing();

        System.out.println(parkingLot.parkVehicle("ABC-1234"));
        System.out.println(parkingLot.parkVehicle("ABC-1235"));
        System.out.println(parkingLot.parkVehicle("XYZ-9999"));

        Thread.sleep(2000);

        System.out.println(parkingLot.exitVehicle("ABC-1234"));

        parkingLot.getStatistics();
    }
}

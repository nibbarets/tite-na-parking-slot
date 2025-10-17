import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

class ParkingData {
    String plate;
    String type;
    String slot;
    LocalDateTime inTime;
    LocalDateTime outTime;
    long hours;
    double fee;

    private static final DateTimeFormatter CSV_FMT =
            DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a");

    public ParkingData(String plate, String type, String slot, LocalDateTime inTime) {
        this.plate = plate;
        this.type = type;
        this.slot = slot;
        this.inTime = inTime;
        this.outTime = null;
        this.hours = 0;
        this.fee = 0.0;
    }

    public void remove(LocalDateTime userOut) {
        this.outTime = userOut;
        Duration d = Duration.between(inTime, outTime);
        this.hours = (long) Math.ceil(d.toMinutes() / 60.0);

        if (type.equalsIgnoreCase("Car") || type.equalsIgnoreCase("Van")) {
            this.fee = hours * 20.0;
        } else if (type.equalsIgnoreCase("Motorcycle")) {
            this.fee = hours * 10.0;
        }
    }

    public String formatTime(LocalDateTime t) {
        if (t == null) return "-";
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a");
        return t.format(fmt);
    }

    public String toCSV() {
        String in = inTime.format(CSV_FMT);
        String out = (outTime == null) ? "" : outTime.format(CSV_FMT);
        return String.join(",", plate, type, slot, in, out,
                String.valueOf(hours), String.valueOf(fee));
    }

    public static ParkingData fromCSV(String line) {
        try {
            String[] parts = line.split(",", -1);
            if (parts.length < 7) return null;

            ParkingData data = new ParkingData(
                    parts[0], parts[1], parts[2],
                    LocalDateTime.parse(parts[3], CSV_FMT)
            );

            if (parts[4] != null && !parts[4].trim().isEmpty()) {
                data.outTime = LocalDateTime.parse(parts[4], CSV_FMT);
                data.hours = Long.parseLong(parts[5]);
                data.fee = Double.parseDouble(parts[6]);
            }
            return data;
        } catch (Exception e) {
            return null;
        }
    }
}

public class ParkingSystem {
    private static final String CSV_FILE = "parking_data.csv";
    private static final String REPORT_FILE = "parking_report.txt";

    static ArrayList<ParkingData> list = new ArrayList<>();
    static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        loadData();
        preload();
        saveAll();

        String choice;
        do {
            menu();
            choice = sc.nextLine().trim().toUpperCase();

            switch (choice) {
                case "A" -> showParked();
                case "B" -> park();
                case "C" -> remove();
                case "D" -> report();
                case "E" -> {
                    saveAll();
                    System.out.println("Thank you!");
                }
                default -> System.out.println("Invalid choice. Try again.");
            }
        } while (!choice.equals("E"));
    }

    static void menu() {
        System.out.println("\n=== PARKING LOT SYSTEM ===");
        System.out.println("A. View Parked Vehicles");
        System.out.println("B. Park a Vehicle");
        System.out.println("C. Remove a Vehicle");
        System.out.println("D. Generate Report");
        System.out.println("E. Exit");
        System.out.print("Enter choice: ");
    }

    static void showParked() {
        System.out.println("\n--- CURRENTLY PARKED ---");
        boolean any = false;
        System.out.printf("%-3s %-12s %-10s %-12s %-12s %-6s%n",
                "#", "Date", "Time-in", "Plate", "Type", "Slot");

        int n = 1;
        DateTimeFormatter dFmt = DateTimeFormatter.ofPattern("MM/dd/yyyy");
        DateTimeFormatter tFmt = DateTimeFormatter.ofPattern("hh:mm a");

        for (ParkingData d : list) {
            if (d.outTime == null) {
                any = true;
                String date = d.inTime.format(dFmt);
                String time = d.inTime.format(tFmt);
                System.out.printf("%-3d %-12s %-10s %-12s %-12s %-6s%n",
                        n++, date, time, d.plate, d.type, d.slot);
            }
        }

        if (!any) System.out.println("No vehicles parked.");
    }

    static void park() {
        System.out.print("Enter Plate Number: ");
        String plate = sc.nextLine().trim();

        if (plate.isEmpty()) {
            System.out.println("Plate number cannot be empty!");
            return;
        }

        for (ParkingData d : list) {
            if (d.plate.equalsIgnoreCase(plate) && d.outTime == null) {
                System.out.println("Vehicle already parked!");
                return;
            }
        }

        System.out.print("Enter Vehicle Type (Car/Motorcycle/Van): ");
        String type = sc.nextLine().trim();

        if (!type.equalsIgnoreCase("Car") && !type.equalsIgnoreCase("Motorcycle") && !type.equalsIgnoreCase("Van")) {
            System.out.println("Invalid type!");
            return;
        }

        System.out.print("Enter Slot: ");
        String slot = sc.nextLine().trim();

        for (ParkingData d : list) {
            if (d.slot.equalsIgnoreCase(slot) && d.outTime == null) {
                System.out.println("Slot already taken!");
                return;
            }
        }

        System.out.print("Enter Time-In (hh:mm AM/PM): ");
        String tIn = sc.nextLine().trim();
        LocalDateTime inTime;

        try {
            DateTimeFormatter tFmt = DateTimeFormatter.ofPattern("hh:mm a");
            LocalTime parsed = LocalTime.parse(tIn.toUpperCase(), tFmt);
            inTime = LocalDateTime.of(LocalDate.now(), parsed);
        } catch (Exception e) {
            System.out.println("Invalid time format!");
            return;
        }

        ParkingData d = new ParkingData(plate, type, slot, inTime);
        list.add(d);
        saveAll();
        System.out.println("Vehicle parked successfully at " + d.formatTime(d.inTime));
    }

    static void remove() {
        System.out.print("Enter Plate Number: ");
        String plate = sc.nextLine().trim();

        for (ParkingData d : list) {
            if (d.plate.equalsIgnoreCase(plate) && d.outTime == null) {
                System.out.print("Enter Time-Out (hh:mm AM/PM): ");
                String tOut = sc.nextLine().trim();
                LocalDateTime outTime;

                try {
                    DateTimeFormatter tFmt = DateTimeFormatter.ofPattern("hh:mm a");
                    LocalTime parsed = LocalTime.parse(tOut.toUpperCase(), tFmt);
                    outTime = LocalDateTime.of(LocalDate.now(), parsed);
                } catch (Exception e) {
                    System.out.println("Invalid time format!");
                    return;
                }

                d.remove(outTime);
                saveAll();
                System.out.println("\n--- VEHICLE REMOVED ---");
                System.out.println("Plate: " + d.plate);
                System.out.println("Type: " + d.type);
                System.out.println("In: " + d.formatTime(d.inTime));
                System.out.println("Out: " + d.formatTime(d.outTime));
                System.out.println("Hours: " + d.hours);
                System.out.printf("Fee: PHP %.2f%n", d.fee);
                return;
            }
        }
        System.out.println("Vehicle not found!");
    }

    static void report() {
        List<ParkingData> done = new ArrayList<>();
        for (ParkingData d : list) {
            if (d.outTime != null) done.add(d);
        }

        if (done.isEmpty()) {
            System.out.println("\nNo completed records.");
            return;
        }

        System.out.println("\n--- REPORT ---");
        System.out.printf("%-3s %-12s %-10s %-12s %-12s %-7s %-10s%n",
                "#", "Date", "Time-in", "Plate", "Type", "Hours", "Fee");

        int n = 1;
        double total = 0;
        DateTimeFormatter dFmt = DateTimeFormatter.ofPattern("MM/dd/yyyy");
        DateTimeFormatter tFmt = DateTimeFormatter.ofPattern("hh:mm a");

        for (ParkingData d : done) {
            String date = d.inTime.format(dFmt);
            String t = d.inTime.format(tFmt);
            System.out.printf("%-3d %-12s %-10s %-12s %-12s %-7d %-10.2f%n",
                    n++, date, t, d.plate, d.type, d.hours, d.fee);
            total += d.fee;
        }

        System.out.println();
        System.out.println("Total Vehicles: " + done.size());
        System.out.printf("Total Fees: PHP %.2f%n", total);
        saveReport();
    }

    static void saveAll() {
        saveCSV();
        saveReport();
    }

    static void saveCSV() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(CSV_FILE))) {
            for (ParkingData d : list) {
                pw.println(d.toCSV());
            }
        } catch (IOException e) {
            System.out.println("Error saving CSV: " + e.getMessage());
        }
    }

    static void saveReport() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(REPORT_FILE))) {
            pw.println("--- PARKING RECORDS ---");
            pw.printf("%-3s %-12s %-10s %-12s %-12s %-6s %-12s %-7s %-10s%n",
                    "#", "Date", "Time-in", "Plate", "Type", "Slot",
                    "Time-out", "Hours", "Fee");

            int n = 1;
            DateTimeFormatter dFmt = DateTimeFormatter.ofPattern("MM/dd/yyyy");
            DateTimeFormatter tFmt = DateTimeFormatter.ofPattern("hh:mm a");

            for (ParkingData d : list) {
                String date = d.inTime.format(dFmt);
                String tIn = d.inTime.format(tFmt);
                String tOut = (d.outTime == null) ? "-" : d.outTime.format(tFmt);
                String hrs = (d.outTime == null) ? "-" : String.valueOf(d.hours);
                String fee = (d.outTime == null) ? "-" : String.format("%.2f", d.fee);

                pw.printf("%-3d %-12s %-10s %-12s %-12s %-6s %-12s %-7s %-10s%n",
                        n++, date, tIn, d.plate, d.type, d.slot, tOut, hrs, fee);
            }

            long totalCars = list.stream().filter(r -> r.outTime != null).count();
            double totalFees = list.stream().filter(r -> r.outTime != null)
                    .mapToDouble(r -> r.fee).sum();

            pw.println();
            pw.println("Total Vehicles: " + totalCars);
            pw.printf("Total Fees: PHP %.2f%n", totalFees);

        } catch (IOException e) {
            System.out.println("Error saving report: " + e.getMessage());
        }
    }

    static void loadData() {
        File f = new File(CSV_FILE);
        if (!f.exists()) return;

        try (Scanner file = new Scanner(f)) {
            while (file.hasNextLine()) {
                String line = file.nextLine();
                ParkingData d = ParkingData.fromCSV(line);
                if (d != null) list.add(d);
            }
        } catch (IOException e) {
            System.out.println("Error loading CSV: " + e.getMessage());
        }
    }

    static void preload() {
        Set<String> exist = new HashSet<>();
        for (ParkingData d : list) exist.add(d.plate.toUpperCase());

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a");

        if (!exist.contains("ABC1234")) {
            list.add(new ParkingData("ABC1234", "Car", "P1",
                    LocalDateTime.parse("09/10/2024 08:00 AM", fmt)));
        }
        if (!exist.contains("XYZ5678")) {
            list.add(new ParkingData("XYZ5678", "Motorcycle", "P2",
                    LocalDateTime.parse("09/12/2024 09:15 AM", fmt)));
        }
        if (!exist.contains("GHI7890")) {
            list.add(new ParkingData("GHI7890", "Van", "P3",
                    LocalDateTime.parse("09/14/2024 10:30 AM", fmt)));
        }
    }
}

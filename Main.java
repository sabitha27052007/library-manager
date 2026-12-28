import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Main {
    record Loan(String id, int daysOverdue, boolean returned) {
        String status() {
            return returned ? "RETURNED" : (daysOverdue > 14 ? "OVERDUE" : "LOANED");
        }

        int fee() {
            if (returned || daysOverdue <= 14) {
                return 0;
            }
            return (daysOverdue - 14) * 2;
        }

        String toLine() {
            return id + "," + daysOverdue + "," + returned;
        }

        static Loan fromLine(String line) {
            String[] parts = line.split(",");
            return new Loan(parts[0].trim(), Integer.parseInt(parts[1].trim()), Boolean.parseBoolean(parts[2].trim()));
        }
    }

    static void requireNonNegativeDays(int days) {
        if (days < 0) {
            throw new IllegalArgumentException("Days must be >= 0");
        }
    }

    static void saveAll(Path file, Map<String, Loan> loans) throws IOException {
        List<String> lines = new ArrayList<>();
        for (Loan loan : loans.values()) {
            lines.add(loan.toLine());
        }
        Files.write(file, lines, StandardCharsets.UTF_8);
    }

    static Map<String, Loan> loadAll(Path file) throws IOException {
        Map<String, Loan> loans = new LinkedHashMap<>();
        if (!Files.exists(file)) {
            return loans;
        }
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (!line.isBlank()) {
                Loan loan = Loan.fromLine(line);
                loans.put(loan.id(), loan);
            }
        }
        return loans;
    }

    public static void main(String[] args) throws IOException {
        Path file = Path.of(args.length > 0 ? args[0] : "loans.csv");
        Map<String, Loan> loans = loadAll(file);

        System.out.println("Loaded " + loans.size() + " loans:");
        for (Loan loan : loans.values()) {
            System.out.println("  " + loan.id() + " -> " + loan.status() + ", fee=" + loan.fee());
        }

        Loan previous = loans.get("BK-101");
        if (previous != null) {
            try {
                int candidateDays = 14;
                requireNonNegativeDays(candidateDays);
                loans.put("BK-101", new Loan(previous.id(), candidateDays, true));
                saveAll(file, loans);
                System.out.println("Updated BK-101 -> " + loans.get("BK-101").status() + ", fee=" + loans.get("BK-101").fee());
            } catch (IllegalArgumentException e) {
                loans.put("BK-101", previous);
                System.out.println("Rejected edit: " + e.getMessage());
            }
        }
    }
}
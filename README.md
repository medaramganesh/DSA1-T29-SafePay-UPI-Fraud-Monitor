//# DSA1-T29-SafePay-UPI-Fraud-Monitor
import java.util.*;

public class SafePay {

    static class Payment {
        final String upiId;
        final double amount;
        final int score;

        Payment(String upiId, double amount, int score) {
            this.upiId = upiId;
            this.amount = amount;
            this.score = score;
        }

        String level() {
            return score >= 60 ? "HIGH" : score >= 30 ? "MEDIUM" : "LOW";
        }

        public String toString() {
            return String.format("%-25s Rs.%-10.2f %s (%d)", upiId, amount, level(), score);
        }
    }

    // HashMap: UPI ID -> number of fraud reports
    static final Map<String, Integer> reports = new HashMap<>();
    // HashSet: payees already paid
    static final Set<String> knownPayees = new HashSet<>();
    // ArrayList: payment history
    static final List<Payment> history = new ArrayList<>();
    // Queue: times of recent payments
    static final Deque<Long> recent = new ArrayDeque<>();
    // PriorityQueue: riskiest alert comes first
    static final PriorityQueue<Payment> alerts =
            new PriorityQueue<>((a, b) -> b.score - a.score);

    static final String[] SCAM_WORDS = {"lottery", "prize", "refund", "kyc", "cashback"};
    static final Scanner in = new Scanner(System.in);

    static String read(String prompt) {
        System.out.print(prompt);
        if (!in.hasNextLine()) System.exit(0);
        return in.nextLine().trim().toLowerCase();
    }

    static int riskScore(String upiId, double amount) {
        int score = 0;
        if (reports.containsKey(upiId)) {
            score += 60;
            System.out.println(" - Payee has fraud reports: " + reports.get(upiId));
        }
        for (String word : SCAM_WORDS) {
            if (upiId.contains(word)) {
                score += 30;
                System.out.println(" - Suspicious word in UPI ID: " + word);
                break;
            }
        }
        if (!knownPayees.contains(upiId)) {
            score += 10;
            System.out.println(" - New payee");
        }
        if (amount >= 10000) {
            score += 25;
            System.out.println(" - Large amount");
        }
        long now = System.currentTimeMillis();
        while (!recent.isEmpty() && now - recent.peekFirst() > 60_000) {
            recent.pollFirst();
        }
        if (recent.size() >= 3) {
            score += 20;
            System.out.println(" - Too many payments in one minute");
        }
        return Math.min(score, 100);
    }

    static void makePayment() {
        String upiId = read("Payee UPI ID: ");
        if (!upiId.matches("[a-z0-9._-]+@[a-z]+")) {
            System.out.println("Invalid UPI ID (example: ravi@okaxis)");
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(read("Amount: "));
        } catch (NumberFormatException e) {
            System.out.println("Invalid amount");
            return;
        }
        if (!(amount > 0) || Double.isInfinite(amount)) {
            System.out.println("Amount must be a positive number");
            return;
        }
        Payment p = new Payment(upiId, amount, riskScore(upiId, amount));
        System.out.println("Risk: " + p.level() + " (" + p.score + "/100)");
        if (p.score >= 30) {
            alerts.add(p);
            if (!read("WARNING! Continue anyway? (y/n): ").equals("y")) {
                System.out.println("Payment blocked.");
                return;
            }
        }
        history.add(p);
        knownPayees.add(upiId);
        recent.addLast(System.currentTimeMillis());
        System.out.println("Payment recorded (simulation).");
    }

    static void showAlerts() {
        if (alerts.isEmpty()) System.out.println("No alerts.");
        PriorityQueue<Payment> copy = new PriorityQueue<>(alerts);
        while (!copy.isEmpty()) System.out.println(copy.poll());
    }

    public static void main(String[] args) {
        reports.put("winner.lottery@upi", 5);
        reports.put("kyc.update@ybl", 3);

        while (true) {
            System.out.println("\n=== SafePay: UPI Fraud Monitor ===");
            System.out.println("1. Make payment\n2. Report fraud ID\n3. View alerts\n4. View history\n5. Exit");
            switch (read("Choice: ")) {
                case "1": makePayment(); break;
                case "2":
                    reports.merge(read("UPI ID to report: "), 1, Integer::sum);
                    System.out.println("Report saved.");
                    break;
                case "3": showAlerts(); break;
                case "4":
                    if (history.isEmpty()) System.out.println("No payments yet.");
                    history.forEach(System.out::println);
                    break;
                case "5": return;
                default: System.out.println("Invalid choice");
            }
        }
    }
}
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
            return String.format("%-25s Rs.%-10.2f %s (%d)",
                    upiId, amount, level(), score);
        }
    }

    // HashMap: UPI ID -> number of fraud reports
    static final Map<String, Integer> reports = new HashMap<>();

    // HashSet: Payees already paid
    static final Set<String> knownPayees = new HashSet<>();

    // ArrayList: Payment history
    static final List<Payment> history = new ArrayList<>();

    // Deque: Recent payment times
    static final Deque<Long> recent = new ArrayDeque<>();

    // PriorityQueue: Highest risk first
    static final PriorityQueue<Payment> alerts =
            new PriorityQueue<>((a, b) -> b.score - a.score);

    // ArrayList kept sorted: blocked UPI IDs
    static final List<String> blocked = new ArrayList<>();

    // Spending limit for this session (0 = no limit)
    static double limit = 0;

    static final String[] SCAM_WORDS = {
            "lottery", "prize", "refund", "kyc", "cashback"
    };

    // Array: Alphabetically sorted bank handles
    static final String[] BANK_HANDLES = {
            "apl", "axl", "ibl", "okaxis", "okhdfcbank",
            "okicici", "oksbi", "paytm", "upi", "ybl"
    };

    static final Scanner in = new Scanner(System.in);

    static String read(String prompt) {
        System.out.print(prompt);
        if (!in.hasNextLine()) System.exit(0);
        return in.nextLine().trim().toLowerCase();
    }

    static boolean isValidUpi(String id) {
        return id.matches("[a-z0-9._-]+@[a-z]+");
    }

    // Binary Search
    static boolean isKnownHandle(String handle) {
        int low = 0;
        int high = BANK_HANDLES.length - 1;
        while (low <= high) {
            int mid = low + (high - low) / 2;
            int cmp = handle.compareTo(BANK_HANDLES[mid]);
            if (cmp == 0) return true;
            if (cmp < 0) high = mid - 1;
            else low = mid + 1;
        }
        return false;
    }

    // Recursive Edit Distance
    static int editDistance(String a, String b,
                            int i, int j, Integer[][] memo) {
        if (i == a.length()) return b.length() - j;
        if (j == b.length()) return a.length() - i;
        if (memo[i][j] != null) return memo[i][j];
        int result;
        if (a.charAt(i) == b.charAt(j)) {
            result = editDistance(a, b, i + 1, j + 1, memo);
        } else {
            int replace = editDistance(a, b, i + 1, j + 1, memo);
            int delete = editDistance(a, b, i + 1, j, memo);
            int insert = editDistance(a, b, i, j + 1, memo);
            result = 1 + Math.min(replace, Math.min(delete, insert));
        }
        return memo[i][j] = result;
    }

    // Find Similar Payee
    static String findLookalike(String upiId) {
        for (String payee : knownPayees) {
            Integer[][] memo = new Integer[upiId.length()][payee.length()];
            int distance = editDistance(upiId, payee, 0, 0, memo);
            if (distance > 0 && distance <= 2) return payee;
        }
        return null;
    }

    // Recursive Merge Sort
    static void mergeSort(Payment[] arr, int left, int right) {
        if (left >= right) return;
        int mid = left + (right - left) / 2;
        mergeSort(arr, left, mid);
        mergeSort(arr, mid + 1, right);
        Payment[] temp = new Payment[right - left + 1];
        int i = left, j = mid + 1, k = 0;
        while (i <= mid && j <= right)
            temp[k++] = arr[i].amount <= arr[j].amount ? arr[i++] : arr[j++];
        while (i <= mid) temp[k++] = arr[i++];
        while (j <= right) temp[k++] = arr[j++];
        System.arraycopy(temp, 0, arr, left, temp.length);
    }

    // Recursive Binary Search
    static int lowerBound(Payment[] arr, double target, int low, int high) {
        if (low >= high) return low;
        int mid = low + (high - low) / 2;
        if (arr[mid].amount < target)
            return lowerBound(arr, target, mid + 1, high);
        return lowerBound(arr, target, low, mid);
    }

    // Recursive Sum
    static double total(Payment[] arr, int i) {
        if (i == arr.length) return 0;
        return arr[i].amount + total(arr, i + 1);
    }

    // Recursive Maximum
    static double max(Payment[] arr, int i) {
        if (i == arr.length) return 0;
        return Math.max(arr[i].amount, max(arr, i + 1));
    }

    // Recursive Payment History Display
    static void displayHistory(int index) {
        if (index < 0) return;
        System.out.println(history.get(index));
        displayHistory(index - 1);
    }

    // Mask UPI ID
    static String mask(String upiId) {
        int at = upiId.indexOf('@');
        if (at < 0) return upiId;
        int visible = Math.min(2, at);
        StringBuilder sb = new StringBuilder(upiId.substring(0, visible));
        for (int i = visible; i < at; i++) sb.append('*');
        return sb.append(upiId.substring(at)).toString();
    }

    // Risk Score Calculation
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
        if (!isKnownHandle(upiId.substring(upiId.indexOf('@') + 1))) {
            score += 20;
            System.out.println(" - Unrecognised bank handle");
        }
        if (!knownPayees.contains(upiId)) {
            score += 10;
            System.out.println(" - New payee");
            String similar = findLookalike(upiId);
            if (similar != null) {
                score += 30;
                System.out.println(" - Looks similar to a payee you paid before: " + similar);
            }
        }
        if (amount >= 10000) {
            score += 25;
            System.out.println(" - Large amount");
        }
        long now = System.currentTimeMillis();
        while (!recent.isEmpty() && now - recent.peekFirst() > 60_000)
            recent.pollFirst();
        if (recent.size() >= 3) {
            score += 20;
            System.out.println(" - Too many payments in one minute");
        }
        return Math.min(score, 100);
    }

    // NEW: Block or unblock a payee (list stays sorted)
    static void toggleBlock() {
        String id = read("UPI ID to block/unblock: ");
        if (!isValidUpi(id)) {
            System.out.println("Invalid UPI ID");
            return;
        }
        int pos = Collections.binarySearch(blocked, id);
        if (pos >= 0) {
            blocked.remove(pos);
            System.out.println("Unblocked " + id);
        } else {
            blocked.add(-pos - 1, id);
            System.out.println("Blocked " + id);
        }
    }

    // NEW: Spending limit
    static void setLimit() {
        try {
            double value = Double.parseDouble(read("Spending limit (0 to remove): "));
            if (!(value >= 0) || Double.isInfinite(value)) {
                System.out.println("Limit must be 0 or more");
                return;
            }
            limit = value;
            System.out.println("Limit saved.");
        } catch (NumberFormatException e) {
            System.out.println("Invalid amount");
        }
    }

    // NEW: Recursive search of history by part of a UPI ID
    static int searchByName(String key, int index) {
        if (index == history.size()) return 0;
        int found = 0;
        if (history.get(index).upiId.contains(key)) {
            System.out.println(history.get(index));
            found = 1;
        }
        return found + searchByName(key, index + 1);
    }

    // NEW: Top 3 payees by total amount
    static void topPayees() {
        if (history.isEmpty()) {
            System.out.println("No payments yet.");
            return;
        }
        Map<String, Double> totals = new HashMap<>();
        for (Payment p : history)
            totals.merge(p.upiId, p.amount, Double::sum);
        List<Map.Entry<String, Double>> list = new ArrayList<>(totals.entrySet());
        list.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        for (int i = 0; i < Math.min(3, list.size()); i++)
            System.out.printf("%d. %s  Rs.%.2f%n",
                    i + 1, list.get(i).getKey(), list.get(i).getValue());
    }

    // NEW: Remove the most recent payment
    static void undoLast() {
        if (history.isEmpty()) {
            System.out.println("Nothing to undo.");
            return;
        }
        Payment last = history.remove(history.size() - 1);
        alerts.remove(last);
        recent.pollLast();
        if (history.stream().noneMatch(p -> p.upiId.equals(last.upiId)))
            knownPayees.remove(last.upiId);
        System.out.println("Removed: " + last);
    }

    // Make Payment
    static void makePayment() {
        String upiId = read("Payee UPI ID: ");
        if (!isValidUpi(upiId)) {
            System.out.println("Invalid UPI ID (example: ravi@okaxis)");
            return;
        }
        if (Collections.binarySearch(blocked, upiId) >= 0) {
            System.out.println("This payee is blocked. Payment refused.");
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
        if (limit > 0 && total(history.toArray(new Payment[0]), 0) + amount > limit) {
            System.out.println("Payment refused: spending limit exceeded.");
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
        System.out.println("Payment recorded (simulation) to " + mask(upiId));
    }

    // View Alerts
    static void showAlerts() {
        if (alerts.isEmpty()) System.out.println("No alerts.");
        PriorityQueue<Payment> copy = new PriorityQueue<>(alerts);
        while (!copy.isEmpty()) System.out.println(copy.poll());
    }

    // Search Payment By Amount
    static void searchByAmount() {
        if (history.isEmpty()) {
            System.out.println("No payments yet.");
            return;
        }
        double target;
        try {
            target = Double.parseDouble(read("Amount to search: "));
        } catch (NumberFormatException e) {
            System.out.println("Invalid amount");
            return;
        }
        Payment[] arr = history.toArray(new Payment[0]);
        mergeSort(arr, 0, arr.length - 1);
        int i = lowerBound(arr, target, 0, arr.length);
        boolean found = false;
        while (i < arr.length && arr[i].amount == target) {
            System.out.println(arr[i++]);
            found = true;
        }
        if (!found) System.out.println("No payment with that amount.");
    }

    // Payment Statistics
    static void showStatistics() {
        if (history.isEmpty()) {
            System.out.println("No payments yet.");
            return;
        }
        Payment[] arr = history.toArray(new Payment[0]);
        int[] levels = new int[3];
        for (Payment p : arr)
            levels[p.score >= 60 ? 2 : p.score >= 30 ? 1 : 0]++;
        double sum = total(arr, 0);
        System.out.printf("Payments: %d%nTotal: Rs.%.2f%nAverage: Rs.%.2f%nLargest: Rs.%.2f%n",
                arr.length, sum, sum / arr.length, max(arr, 0));
        System.out.println("Low: " + levels[0]
                + "  Medium: " + levels[1] + "  High: " + levels[2]);
    }

    // Main Method
    public static void main(String[] args) {
        reports.put("winner.lottery@upi", 5);
        reports.put("kyc.update@ybl", 3);

        while (true) {
            System.out.println("\n=== SafePay: UPI Fraud Monitor ===");
            System.out.println(
                    "1. Make payment\n"
                    + "2. Report fraud ID\n"
                    + "3. View alerts\n"
                    + "4. View history\n"
                    + "5. Search by amount\n"
                    + "6. Statistics\n"
                    + "7. Block/unblock payee\n"
                    + "8. Set spending limit\n"
                    + "9. Search by UPI ID\n"
                    + "10. Top payees\n"
                    + "11. Undo last payment\n"
                    + "12. Exit");

            switch (read("Choice: ")) {
                case "1": makePayment(); break;
                case "2":
                    String id = read("UPI ID to report: ");
                    if (!isValidUpi(id)) {
                        System.out.println("Invalid UPI ID");
                        break;
                    }
                    reports.merge(id, 1, Integer::sum);
                    System.out.println("Report saved.");
                    break;
                case "3": showAlerts(); break;
                case "4":
                    if (history.isEmpty()) System.out.println("No payments yet.");
                    else displayHistory(history.size() - 1);
                    break;
                case "5": searchByAmount(); break;
                case "6": showStatistics(); break;
                case "7": toggleBlock(); break;
                case "8": setLimit(); break;
                case "9":
                    if (searchByName(read("Name or part of UPI ID: "), 0) == 0)
                        System.out.println("No matching payments.");
                    break;
                case "10": topPayees(); break;
                case "11": undoLast(); break;
                case "12": return;
                default: System.out.println("Invalid choice");
            }
        }
    }
}
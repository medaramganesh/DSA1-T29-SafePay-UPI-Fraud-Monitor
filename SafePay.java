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

    // Binary Search
    static boolean isKnownHandle(String handle) {
        int low = 0;
        int high = BANK_HANDLES.length - 1;

        while (low <= high) {
            int mid = low + (high - low) / 2;

            int cmp = handle.compareTo(BANK_HANDLES[mid]);

            if (cmp == 0) return true;

            if (cmp < 0)
                high = mid - 1;
            else
                low = mid + 1;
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

            result = 1 + Math.min(replace,
                    Math.min(delete, insert));
        }

        return memo[i][j] = result;
    }

    // Find Similar Payee
    static String findLookalike(String upiId) {

        for (String payee : knownPayees) {

            Integer[][] memo =
                    new Integer[upiId.length()][payee.length()];

            int distance =
                    editDistance(upiId, payee, 0, 0, memo);

            if (distance > 0 && distance <= 2)
                return payee;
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

        int i = left;
        int j = mid + 1;
        int k = 0;

        while (i <= mid && j <= right) {

            temp[k++] = arr[i].amount <= arr[j].amount
                    ? arr[i++] : arr[j++];
        }

        while (i <= mid)
            temp[k++] = arr[i++];

        while (j <= right)
            temp[k++] = arr[j++];

        System.arraycopy(temp, 0, arr, left, temp.length);
    }

    // Recursive Binary Search
    static int lowerBound(Payment[] arr, double target,
                          int low, int high) {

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

    // NEW: Recursive Payment History Display
    static void displayHistory(int index) {

        if (index < 0) {
            return;
        }

        System.out.println(history.get(index));

        displayHistory(index - 1);
    }

    // Mask UPI ID
    static String mask(String upiId) {

        int at = upiId.indexOf('@');

        if (at < 0) return upiId;

        int visible = Math.min(2, at);

        StringBuilder sb =
                new StringBuilder(upiId.substring(0, visible));

        for (int i = visible; i < at; i++)
            sb.append('*');

        return sb.append(upiId.substring(at)).toString();
    }

    // Risk Score Calculation
    static int riskScore(String upiId, double amount) {

        int score = 0;

        if (reports.containsKey(upiId)) {

            score += 60;

            System.out.println(" - Payee has fraud reports: "
                    + reports.get(upiId));
        }

        for (String word : SCAM_WORDS) {

            if (upiId.contains(word)) {

                score += 30;

                System.out.println(
                        " - Suspicious word in UPI ID: " + word);

                break;
            }
        }

        if (!isKnownHandle(
                upiId.substring(upiId.indexOf('@') + 1))) {

            score += 20;

            System.out.println(" - Unrecognised bank handle");
        }

        if (!knownPayees.contains(upiId)) {

            score += 10;

            System.out.println(" - New payee");

            String similar = findLookalike(upiId);

            if (similar != null) {

                score += 30;

                System.out.println(
                        " - Looks similar to a payee you paid before: "
                                + similar);
            }
        }

        if (amount >= 10000) {

            score += 25;

            System.out.println(" - Large amount");
        }

        long now = System.currentTimeMillis();

        while (!recent.isEmpty()
                && now - recent.peekFirst() > 60_000) {

            recent.pollFirst();
        }

        if (recent.size() >= 3) {

            score += 20;

            System.out.println(
                    " - Too many payments in one minute");
        }

        return Math.min(score, 100);
    }

    // Make Payment
    static void makePayment() {

        String upiId = read("Payee UPI ID: ");

        if (!upiId.matches("[a-z0-9._-]+@[a-z]+")) {

            System.out.println(
                    "Invalid UPI ID (example: ravi@okaxis)");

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

            System.out.println(
                    "Amount must be a positive number");

            return;
        }

        Payment p = new Payment(
                upiId, amount, riskScore(upiId, amount));

        System.out.println(
                "Risk: " + p.level() + " (" + p.score + "/100)");

        if (p.score >= 30) {

            alerts.add(p);

            if (!read(
                    "WARNING! Continue anyway? (y/n): ").equals("y")) {

                System.out.println("Payment blocked.");

                return;
            }
        }

        history.add(p);

        knownPayees.add(upiId);

        recent.addLast(System.currentTimeMillis());

        System.out.println(
                "Payment recorded (simulation) to " + mask(upiId));
    }

    // View Alerts
    static void showAlerts() {

        if (alerts.isEmpty())
            System.out.println("No alerts.");

        PriorityQueue<Payment> copy =
                new PriorityQueue<>(alerts);

        while (!copy.isEmpty())
            System.out.println(copy.poll());
    }

    // Search Payment By Amount
    static void searchByAmount() {

        if (history.isEmpty()) {

            System.out.println("No payments yet.");

            return;
        }

        double target;

        try {

            target = Double.parseDouble(
                    read("Amount to search: "));

        } catch (NumberFormatException e) {

            System.out.println("Invalid amount");

            return;
        }

        Payment[] arr =
                history.toArray(new Payment[0]);

        mergeSort(arr, 0, arr.length - 1);

        int i = lowerBound(
                arr, target, 0, arr.length);

        boolean found = false;

        while (i < arr.length && arr[i].amount == target) {

            System.out.println(arr[i++]);

            found = true;
        }

        if (!found)
            System.out.println(
                    "No payment with that amount.");
    }

    // Payment Statistics
    static void showStatistics() {

        if (history.isEmpty()) {

            System.out.println("No payments yet.");

            return;
        }

        Payment[] arr =
                history.toArray(new Payment[0]);

        int[] levels = new int[3];

        for (Payment p : arr) {

            levels[p.score >= 60 ? 2 :
                    p.score >= 30 ? 1 : 0]++;
        }

        double sum = total(arr, 0);

        System.out.printf(
                "Payments: %d%nTotal: Rs.%.2f%nAverage: Rs.%.2f%nLargest: Rs.%.2f%n",
                arr.length,
                sum,
                sum / arr.length,
                max(arr, 0));

        System.out.println(
                "Low: " + levels[0]
                + "  Medium: " + levels[1]
                + "  High: " + levels[2]);
    }

    // Main Method
    public static void main(String[] args) {

        reports.put("winner.lottery@upi", 5);

        reports.put("kyc.update@ybl", 3);

        while (true) {

            System.out.println(
                    "\n=== SafePay: UPI Fraud Monitor ===");

            System.out.println(
                    "1. Make payment\n"
                    + "2. Report fraud ID\n"
                    + "3. View alerts\n"
                    + "4. View history\n"
                    + "5. Search by amount\n"
                    + "6. Statistics\n"
                    + "7. Exit");

            switch (read("Choice: ")) {

                case "1":
                    makePayment();
                    break;

                case "2":

                    String id = read("UPI ID to report: ");

                    if (!id.matches("[a-z0-9._-]+@[a-z]+")) {

                        System.out.println("Invalid UPI ID");

                        break;
                    }

                    reports.merge(id, 1, Integer::sum);

                    System.out.println("Report saved.");

                    break;

                case "3":
                    showAlerts();
                    break;

                case "4":

                    if (history.isEmpty()) {

                        System.out.println("No payments yet.");

                    } else {

                        displayHistory(history.size() - 1);
                    }

                    break;

                case "5":
                    searchByAmount();
                    break;

                case "6":
                    showStatistics();
                    break;

                case "7":
                    return;

                default:
                    System.out.println("Invalid choice");
            }
        }
    }
}
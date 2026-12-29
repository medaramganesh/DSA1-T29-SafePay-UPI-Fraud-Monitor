import java.util.*;
import java.io.*;

class Transaction {
    int id;
    String sender, receiver;
    double amount;
    int riskScore;
    String status;

    Transaction(int id, String sender, String receiver,
                double amount, int riskScore, String status) {
        this.id = id;
        this.sender = sender;
        this.receiver = receiver;
        this.amount = amount;
        this.riskScore = riskScore;
        this.status = status;
    }

    void display() {
        System.out.println("--------------------------------");
        System.out.println("Transaction ID : " + id);
        System.out.println("Sender         : " + sender);
        System.out.println("Receiver       : " + receiver);
        System.out.println("Amount         : Rs." + amount);
        System.out.println("Risk Score     : " + riskScore);
        System.out.println("Status         : " + status);
    }
}

public class SafePay {

    static Scanner sc = new Scanner(System.in);

    static ArrayList<Transaction> transactions =
            new ArrayList<>();

    static HashMap<String, String> users =
            new HashMap<>();

    static HashSet<String> fraudUPI =
            new HashSet<>();

    static HashSet<String> duplicatePayments =
            new HashSet<>();

    static int transactionID = 1001;

    // USER REGISTRATION
    static void register() {

        System.out.print("Enter username: ");
        String name = sc.nextLine();

        if (users.containsKey(name)) {
            System.out.println("Username already exists!");
            return;
        }

        System.out.print("Create password: ");
        String password = sc.nextLine();

        users.put(name, password);

        System.out.println("Registration successful!");
    }

    // USER LOGIN
    static boolean login() {

        System.out.print("Enter username: ");
        String name = sc.nextLine();

        System.out.print("Enter password: ");
        String password = sc.nextLine();

        if (users.containsKey(name) &&
                users.get(name).equals(password)) {

            System.out.println("Login successful!");
            return true;
        }

        System.out.println("Invalid username or password!");
        return false;
    }

    // RECURSION: COUNT PREVIOUS PAYMENTS
    static int countPayments(String upi, int index) {

        if (index >= transactions.size())
            return 0;

        int count = 0;

        if (transactions.get(index).receiver.equals(upi))
            count = 1;

        return count + countPayments(upi, index + 1);
    }

    // FRAUD DETECTION
    static int calculateRisk(String upi, double amount) {

        int risk = 0;

        // HashSet lookup: O(1) average
        if (fraudUPI.contains(upi))
            risk += 60;

        // Amount checking
        if (amount >= 50000)
            risk += 25;
        else if (amount >= 10000)
            risk += 10;

        // Recursive payment analysis
        int previous = countPayments(upi, 0);

        if (previous >= 3)
            risk += 20;

        return Math.min(risk, 100);
    }

    // DUPLICATE PAYMENT DETECTION
    static boolean checkDuplicate(String sender,
                                  String receiver,
                                  double amount) {

        String key = sender + receiver + amount;

        if (duplicatePayments.contains(key))
            return true;

        duplicatePayments.add(key);

        return false;
    }

    // MAKE PAYMENT
    static void makePayment(String username) {

        System.out.print("Enter receiver UPI ID: ");
        String receiver = sc.nextLine();

        if (!receiver.matches("[A-Za-z0-9._-]+@[A-Za-z0-9]+")) {
            System.out.println("Invalid UPI ID!");
            return;
        }

        System.out.print("Enter amount: ");
        double amount = sc.nextDouble();
        sc.nextLine();

        if (amount <= 0) {
            System.out.println("Invalid amount!");
            return;
        }

        boolean duplicate =
                checkDuplicate(username, receiver, amount);

        int risk = calculateRisk(receiver, amount);

        if (duplicate)
            risk += 50;

        risk = Math.min(risk, 100);

        String status;

        if (risk >= 60) {
            status = "HIGH RISK - BLOCKED";
        }
        else if (risk >= 30) {
            status = "MEDIUM RISK - WARNING";
        }
        else {
            status = "LOW RISK - APPROVED";
        }

        Transaction t = new Transaction(
                transactionID++,
                username,
                receiver,
                amount,
                risk,
                status
        );

        transactions.add(t);

        saveTransaction(t);

        System.out.println("\n===== PAYMENT RESULT =====");
        t.display();

        if (risk >= 60)
            System.out.println("ALERT: Suspicious payment blocked!");
        else if (risk >= 30)
            System.out.println("WARNING: Verify receiver before proceeding.");
        else
            System.out.println("Payment simulation successful!");
    }

    // SAVE TRANSACTION
    static void saveTransaction(Transaction t) {

        try (FileWriter fw =
                     new FileWriter("transactions.txt", true)) {

            fw.write(t.id + "," + t.sender + "," +
                    t.receiver + "," + t.amount + "," +
                    t.riskScore + "," + t.status + "\n");

        }
        catch (IOException e) {
            System.out.println("File saving error!");
        }
    }

    // LINEAR SEARCH: O(n)
    static void searchTransaction() {

        System.out.print("Enter transaction ID: ");
        int id = sc.nextInt();
        sc.nextLine();

        for (Transaction t : transactions) {

            if (t.id == id) {
                t.display();
                return;
            }
        }

        System.out.println("Transaction not found!");
    }

    // TRANSACTION HISTORY
    static void history(String username) {

        System.out.println("\n===== TRANSACTION HISTORY =====");

        boolean found = false;

        for (Transaction t : transactions) {

            if (t.sender.equals(username)) {
                t.display();
                found = true;
            }
        }

        if (!found)
            System.out.println("No transactions found.");
    }

    // REPORT FRAUD
    static void reportFraud() {

        System.out.print("Enter suspicious UPI ID: ");
        String upi = sc.nextLine();

        if (!upi.matches("[A-Za-z0-9._-]+@[A-Za-z0-9]+")) {
            System.out.println("Invalid UPI ID!");
            return;
        }

        fraudUPI.add(upi);

        System.out.println("Fraud UPI ID reported successfully!");
    }

    // DISPLAY FRAUD UPI IDS
    static void showFraudReports() {

        System.out.println("\n===== FRAUD REPORTS =====");

        if (fraudUPI.isEmpty()) {
            System.out.println("No fraud reports available.");
            return;
        }

        for (String upi : fraudUPI) {
            System.out.println("Suspicious UPI: " + upi);
        }
    }

    // NESTED LOOPS: O(n²)
    static void detectRepeatedPayees() {

        System.out.println("\n===== REPEATED PAYEE ANALYSIS =====");

        boolean found = false;

        for (int i = 0; i < transactions.size(); i++) {

            int count = 0;

            for (int j = 0; j < transactions.size(); j++) {

                if (transactions.get(i).receiver.equals(
                        transactions.get(j).receiver)) {
                    count++;
                }
            }

            if (count >= 2) {
                System.out.println(
                        transactions.get(i).receiver +
                        " received " + count + " transactions."
                );
                found = true;
            }
        }

        if (!found)
            System.out.println("No repeated payees found.");
    }

    // SORT TRANSACTIONS BY RISK
    static void sortByRisk() {

        ArrayList<Transaction> sorted =
                new ArrayList<>(transactions);

        sorted.sort(
                (a, b) -> Integer.compare(
                        b.riskScore, a.riskScore)
        );

        System.out.println("\n===== RISK RANKING =====");

        for (Transaction t : sorted)
            t.display();
    }

    // ADMIN LOGIN
    static void admin() {

        System.out.print("Enter admin password: ");
        String password = sc.nextLine();

        if (!password.equals("admin123")) {
            System.out.println("Access denied!");
            return;
        }

        while (true) {

            System.out.println("\n===== ADMIN DASHBOARD =====");
            System.out.println("1. View All Transactions");
            System.out.println("2. View Fraud Reports");
            System.out.println("3. Repeated Payee Analysis");
            System.out.println("4. Sort By Risk");
            System.out.println("5. Search Transaction");
            System.out.println("6. Logout");

            System.out.print("Enter choice: ");
            int choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {

                case 1:
                    for (Transaction t : transactions)
                        t.display();
                    break;

                case 2:
                    showFraudReports();
                    break;

                case 3:
                    detectRepeatedPayees();
                    break;

                case 4:
                    sortByRisk();
                    break;

                case 5:
                    searchTransaction();
                    break;

                case 6:
                    return;

                default:
                    System.out.println("Invalid choice!");
            }
        }
    }

    // USER DASHBOARD
    static void userMenu(String username) {

        while (true) {

            System.out.println("\n===== SAFEPAY DASHBOARD =====");
            System.out.println("Welcome " + username);

            System.out.println("1. Make UPI Payment");
            System.out.println("2. Transaction History");
            System.out.println("3. Search Transaction");
            System.out.println("4. Report Fraud");
            System.out.println("5. View Fraud Reports");
            System.out.println("6. Logout");

            System.out.print("Enter choice: ");

            int choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {

                case 1:
                    makePayment(username);
                    break;

                case 2:
                    history(username);
                    break;

                case 3:
                    searchTransaction();
                    break;

                case 4:
                    reportFraud();
                    break;

                case 5:
                    showFraudReports();
                    break;

                case 6:
                    return;

                default:
                    System.out.println("Invalid choice!");
            }
        }
    }

    // MAIN METHOD
    public static void main(String[] args) {

        while (true) {

            System.out.println("\n================================");
            System.out.println("       SAFEPAY UPI MONITOR");
            System.out.println("================================");

            System.out.println("1. Register");
            System.out.println("2. User Login");
            System.out.println("3. Admin Login");
            System.out.println("4. Exit");

            System.out.print("Enter choice: ");

            int choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {

                case 1:
                    register();
                    break;

                case 2:
                    if (login()) {
                        System.out.print("Enter your username: ");
                        String username = sc.nextLine();
                        userMenu(username);
                    }
                    break;

                case 3:
                    admin();
                    break;

                case 4:
                    System.out.println("Thank you for using SafePay!");
                    return;

                default:
                    System.out.println("Invalid choice!");
            }
        }
    }
}
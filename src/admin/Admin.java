package admin;

import config.config;
import java.util.InputMismatchException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Handles all functionalities for the Admin role,
 * primarily focused on managing services, contracts, and payments.
 */
public class Admin {

    private final Scanner scanner;
    private final config dbConfig;
    private final int currentUserId; // User ID of the logged-in admin

    /**
     * Constructor for the Admin class.
     * @param scanner The shared Scanner object for user input.
     * @param adminId The ID of the currently logged-in Admin user.
     */
    public Admin(Scanner scanner, int adminId) {
        this.scanner = scanner;
        this.currentUserId = adminId;
        this.dbConfig = new config();
    }
    
    // Helper to clear the screen
    private void clearScreen() {
        StringBuilder separator = new StringBuilder();
        for (int i = 0; i < 50; i++) {
            separator.append("-");
        }
        System.out.println("\n" + separator.toString() + "\n");
    }

    // Helper for command input to ensure uniformity (numbers 1-5 for ADD, VIEW, UPDATE, DELETE, EXIT)
    private int promptMenuChoice(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                int choice = scanner.nextInt();
                scanner.nextLine(); // Consume newline
                if (choice >= 1 && choice <= 5) {
                    return choice;
                } else {
                    System.out.println("Invalid choice. Please select 1, 2, 3, 4, or 5.");
                }
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a number.");
                scanner.nextLine(); // Consume invalid input
            }
        }
    }
    
    /**
     * Helper method to safely convert objects returned by SQLite (Integer or Long) to int.
     */
    private int getIntFromObject(Object obj) {
        if (obj == null) {
            return 0;
        }
        if (obj instanceof Integer) {
            return (Integer) obj;
        }
        if (obj instanceof Long) {
            return ((Long) obj).intValue();
        }
        // Handle potential double/float if calculation involves division
        if (obj instanceof Double) {
            return ((Double) obj).intValue();
        }
        return 0; 
    }

    /**
     * Displays the main Admin Menu and delegates to the appropriate management method.
     */
    public void runMenu() {
        int choice;
        do {
            clearScreen();
            System.out.println("--- Admin Main Menu (ID: " + currentUserId + ") ---");
            System.out.println("1. Manage Loan Services");
            System.out.println("2. Manage User Contracts");
            System.out.println("3. Manage User Payments");
            System.out.println("4. Log Out");

            System.out.print("Your choice: ");
            try {
                choice = scanner.nextInt();
                scanner.nextLine(); // Consume newline

                switch (choice) {
                    case 1:
                        manageServicesMenu();
                        break;
                    case 2:
                        manageContractsMenu();
                        break;
                    case 3:
                        managePaymentsMenu();
                        break;
                    case 4:
                        System.out.println("Logging out from Admin Panel...");
                        return; // Exit the method and return to Main's authentication loop
                    default:
                        System.out.println("Invalid choice. Please select 1, 2, 3, or 4.");
                }
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a number.");
                scanner.nextLine(); // Consume the invalid input
            }
        } while (true);
    }

    // =========================================================================
    // --- 1. SERVICE MANAGEMENT --- (Omitted for brevity, assumed functional)
    // =========================================================================

    private void manageServicesMenu() {
        int choice;
        do {
            clearScreen();
            System.out.println("--- Service Management Menu ---");
            System.out.println("1. Add Service");
            System.out.println("2. View Services");
            System.out.println("3. Update Service");
            System.out.println("4. Delete Service");
            System.out.println("5. Exit"); // Back to Main Menu
            
            choice = promptMenuChoice("Your choice (1-5): ");

            switch (choice) {
                case 1: addService(); break;
                case 2: viewServices(); break;
                case 3: updateService(); break;
                case 4: deleteService(); break;
                case 5: return; // Back to Admin Main Menu
            }
        } while (true);
    }
    
    private void viewServices() {
        clearScreen();
        System.out.println("--- All Loan Services ---");
        String sql = "SELECT s_id, s_name, s_description FROM service_tbl";
        List<Map<String, Object>> services = dbConfig.fetchRecords(sql);
        
        if (services.isEmpty()) {
            System.out.println("No services found in the database.");
            return;
        }

        System.out.printf("%-5s | %-30s | %-50s\n", "ID", "Service Name", "Description");
        System.out.println("--------------------------------------------------------------------------------------------------");
        
        for (Map<String, Object> service : services) {
            int id = (int) service.get("s_id");
            String name = (String) service.get("s_name");
            String description = (String) service.get("s_description");

            System.out.printf("%-5d | %-30s | %-50s\n", id, name, description);
        }
        System.out.print("\nPress ENTER to continue...");
        scanner.nextLine();
    }
    
    private void addService() {
        clearScreen();
        System.out.println("--- Add New Loan Service ---");
        System.out.print("Enter Service Name (e.g., Personal Loan): ");
        String name = scanner.nextLine();
        
        System.out.print("Enter Service Description: ");
        String description = scanner.nextLine();
        
        String sql = "INSERT INTO service_tbl (s_name, s_description) VALUES (?, ?)";
        int newId = dbConfig.addRecordAndReturnKey(sql, name, description);
        
        if (newId != -1) {
            System.out.println("\n✅ Service added successfully! ID: " + newId);
        } else {
            System.out.println("\n❌ Failed to add service. Check database logs.");
        }
        System.out.print("\nPress ENTER to continue...");
        scanner.nextLine();
    }

    private void updateService() {
        clearScreen();
        System.out.println("--- Update Existing Loan Service ---");
        viewServices(); // Show current services
        
        System.out.print("\nEnter Service ID to update: ");
        int idToUpdate;
        try {
            idToUpdate = scanner.nextInt();
            scanner.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid input for ID.");
            scanner.nextLine();
            return;
        }
        
        System.out.print("Enter new Service Name (Leave blank to keep current): ");
        String newName = scanner.nextLine();
        
        System.out.print("Enter new Service Description (Leave blank to keep current): ");
        String newDescription = scanner.nextLine();
        
        String fetchSql = "SELECT s_name, s_description FROM service_tbl WHERE s_id = ?";
        List<Map<String, Object>> records = dbConfig.fetchRecords(fetchSql, idToUpdate);
        
        if (records.isEmpty()) {
            System.out.println("Service ID " + idToUpdate + " not found.");
            System.out.print("\nPress ENTER to continue...");
            scanner.nextLine();
            return;
        }
        
        Map<String, Object> currentService = records.get(0);
        
        String finalName = newName.isEmpty() ? (String) currentService.get("s_name") : newName;
        String finalDescription = newDescription.isEmpty() ? (String) currentService.get("s_description") : newDescription;


        String sql = "UPDATE service_tbl SET s_name = ?, s_description = ? WHERE s_id = ?";
        boolean success = dbConfig.updateRecord(sql, finalName, finalDescription, idToUpdate) > 0;
        
        if (success) {
            System.out.println("\n✅ Service ID " + idToUpdate + " updated successfully!");
        } else {
            System.out.println("\n❌ Failed to update service. Check database logs.");
        }
        System.out.print("\nPress ENTER to continue...");
        scanner.nextLine();
    }
    
    private void deleteService() {
        clearScreen();
        System.out.println("--- Delete Loan Service ---");
        viewServices(); // Show current services
        
        System.out.print("\nEnter Service ID to delete (WARNING: This will fail if contracts reference it): ");
        int idToDelete;
        try {
            idToDelete = scanner.nextInt();
            scanner.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid input for ID.");
            scanner.nextLine();
            return;
        }

        System.out.print("Are you sure you want to delete Service ID " + idToDelete + "? (yes/no): ");
        String confirmation = scanner.nextLine().trim().toLowerCase();
        
        if (confirmation.equals("yes")) {
            String sql = "DELETE FROM service_tbl WHERE s_id = ?";
            boolean success = dbConfig.deleteRecord(sql, idToDelete) > 0;
            
            if (success) {
                System.out.println("\n✅ Service ID " + idToDelete + " deleted successfully!");
            } else {
                System.out.println("\n❌ Failed to delete service. It may be referenced by existing contracts.");
            }
        } else {
            System.out.println("\nDeletion cancelled.");
        }
        System.out.print("\nPress ENTER to continue...");
        scanner.nextLine();
    }


    // =========================================================================
    // --- 2. CONTRACT MANAGEMENT --- (Omitted for brevity, assumed functional)
    // =========================================================================
    
    private void manageContractsMenu() {
        int choice;
        do {
            clearScreen();
            System.out.println("--- Contract Management Menu ---");
            System.out.println("1. Add Contract");
            System.out.println("2. View Contracts");
            System.out.println("3. Update Contract");
            System.out.println("4. Delete Contract");
            System.out.println("5. Exit"); // Back to Main Menu
            
            choice = promptMenuChoice("Your choice (1-5): ");

            switch (choice) {
                case 1: addContract(); break;
                case 2: viewContracts(); break;
                case 3: updateContract(); break;
                case 4: deleteContract(); break;
                case 5: return; // Back to Admin Main Menu
            }
        } while (true);
    }
    
    private void addContract() {
        clearScreen();
        System.out.println("--- Add New Contract (Requires Debtor ID and Service ID) ---");
        System.out.println("NOTE: In a real system, contracts are usually created by the Debtor (with Admin approval).");
        
        // Collect Debtor ID
        int uId = -1;
        while (uId == -1) {
            System.out.print("Enter Debtor User ID (u_id): ");
            try {
                uId = scanner.nextInt();
                scanner.nextLine(); 
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a number for Debtor ID.");
                scanner.nextLine();
            }
        }
        
        // Collect Service ID
        int sId = -1;
        while (sId == -1) {
            System.out.print("Enter Service ID (s_id): ");
            try {
                sId = scanner.nextInt();
                scanner.nextLine(); 
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a number for Service ID.");
                scanner.nextLine();
            }
        }

        // Collect Loan Amount
        double amount = -1.0;
        while (amount < 0) {
            System.out.print("Enter Loan Amount for Contract (e.g., 5000): ");
            try {
                amount = scanner.nextDouble();
                scanner.nextLine(); // Consume newline
                if (amount < 0) {
                    System.out.println("Amount cannot be negative.");
                }
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a numerical amount.");
                scanner.nextLine(); // Consume invalid input
                amount = -1.0; // Reset amount to loop again
            }
        }
        
        int finalAmount = (int) amount;


        // Collect dates
        System.out.print("Enter Contract Start Date (YYYY-MM-DD): ");
        String startDate = scanner.nextLine();
        System.out.print("Enter Contract End Date (YYYY-MM-DD): ");
        String endDate = scanner.nextLine();

        // Default status for new contract
        String status = "Active";
        
        String sql = "INSERT INTO contract_tbl (u_id, s_id, loan_amount, contract_start_date, contract_end_date, contract_status) VALUES (?, ?, ?, ?, ?, ?)";
        int newId = dbConfig.addRecordAndReturnKey(sql, uId, sId, finalAmount, startDate, endDate, status);
        
        if (newId != -1) {
            System.out.println("\n✅ Contract added successfully! Contract ID: " + newId);
        } else {
            System.out.println("\n❌ Failed to add contract. Check database logs or ensure Debtor/Service IDs exist.");
        }
        System.out.print("\nPress ENTER to continue...");
        scanner.nextLine();
    }

    
    private void viewContracts() {
        clearScreen();
        System.out.println("--- All User Contracts ---");
        
        String sql = "SELECT " +
                     "c.c_id, u.u_name, s.s_name, c.loan_amount, c.contract_start_date, c.contract_end_date, c.contract_status " +
                     "FROM contract_tbl c " +
                     "JOIN user_tbl u ON c.u_id = u.u_id " +
                     "JOIN service_tbl s ON c.s_id = s.s_id";

        List<Map<String, Object>> contracts = dbConfig.fetchRecords(sql);
        
        if (contracts.isEmpty()) {
            System.out.println("No contracts found in the database.");
            return;
        }

        System.out.printf("%-5s | %-20s | %-20s | %-10s | %-12s | %-12s | %-15s\n", 
                             "ID", "Debtor Name", "Service Name", "Amount", "Start Date", "End Date", "Status");
        System.out.println("----------------------------------------------------------------------------------------------------------------");
        
        for (Map<String, Object> contract : contracts) {
            
            System.out.printf("%-5d | %-20s | %-20s | %-10d | %-12s | %-12s | %-15s\n", 
                (int) contract.get("c_id"),
                (String) contract.get("u_name"),
                (String) contract.get("s_name"),
                getIntFromObject(contract.get("loan_amount")),
                (String) contract.get("contract_start_date"),
                (String) contract.get("contract_end_date"),
                (String) contract.get("contract_status")
            );
        }
        System.out.print("\nPress ENTER to continue...");
        scanner.nextLine();
    }
    
    private void updateContract() {
        clearScreen();
        System.out.println("--- Update Contract Details ---");
        viewContracts(); // Show current contracts
        
        System.out.print("\nEnter Contract ID to update: ");
        int idToUpdate;
        try {
            idToUpdate = scanner.nextInt();
            scanner.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid input for ID.");
            scanner.nextLine();
            return;
        }
        
        String fetchSql = "SELECT loan_amount, contract_status FROM contract_tbl WHERE c_id = ?";
        List<Map<String, Object>> records = dbConfig.fetchRecords(fetchSql, idToUpdate);
        
        if (records.isEmpty()) {
            System.out.println("Contract ID " + idToUpdate + " not found.");
            System.out.print("\nPress ENTER to continue...");
            scanner.nextLine();
            return;
        }
        
        Map<String, Object> currentContract = records.get(0);

        // Update Amount
        int currentAmount = getIntFromObject(currentContract.get("loan_amount"));
        int newAmount = currentAmount;
        
        System.out.print("Enter new Loan Amount (Current: " + currentAmount + ". Enter 0 to skip, or the full new amount): ");
        try {
            double inputAmount = scanner.nextDouble(); 
            scanner.nextLine(); // Consume newline
            if (inputAmount != 0) {
                newAmount = (int) inputAmount;
            }
        } catch (InputMismatchException e) {
            System.out.println("Invalid input for amount. Keeping current amount.");
            scanner.nextLine();
        }
        
        // Update Status
        String currentStatus = (String) currentContract.get("contract_status");
        System.out.println("\nAvailable Statuses: Active, Completed, Defaulted, Pending_Approval");
        System.out.print("Enter new Status (Current: " + currentStatus + ". Leave blank to keep current): ");
        String newStatusInput = scanner.nextLine().trim();
        String finalStatus = newStatusInput.isEmpty() ? currentStatus : newStatusInput;

        String sql = "UPDATE contract_tbl SET contract_status = ?, loan_amount = ? WHERE c_id = ?";
        boolean success = dbConfig.updateRecord(sql, finalStatus, newAmount, idToUpdate) > 0;
        
        if (success) {
            System.out.println("\n✅ Contract ID " + idToUpdate + " details updated successfully!");
            System.out.println("    New Amount: " + newAmount);
            System.out.println("    New Status: " + finalStatus);
        } else {
            System.out.println("\n❌ Failed to update contract details. Check if ID exists or database logs.");
        }
        System.out.print("\nPress ENTER to continue...");
        scanner.nextLine();
    }

    private void deleteContract() {
        clearScreen();
        System.out.println("--- Delete Contract ---");
        viewContracts(); // Show current contracts
        
        System.out.print("\nEnter Contract ID to delete: ");
        int idToDelete;
        try {
            idToDelete = scanner.nextInt();
            scanner.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid input for ID.");
            scanner.nextLine();
            return;
        }

        // Confirmation
        System.out.print("Are you sure you want to delete Contract ID " + idToDelete + "? (yes/no): ");
        String confirmation = scanner.nextLine().trim().toLowerCase();
        
        if (confirmation.equals("yes")) {
            String sql = "DELETE FROM contract_tbl WHERE c_id = ?";
            boolean success = dbConfig.deleteRecord(sql, idToDelete) > 0;
            
            if (success) {
                System.out.println("\n✅ Contract ID " + idToDelete + " deleted successfully!");
            } else {
                System.out.println("\n❌ Failed to delete contract.");
            }
        } else {
            System.out.println("\nDeletion cancelled.");
        }
        System.out.print("\nPress ENTER to continue...");
        scanner.nextLine();
    }

    // =========================================================================
    // --- 3. PAYMENT MANAGEMENT --- (UPDATED)
    // =========================================================================
    
    private void managePaymentsMenu() {
        int choice;
        do {
            clearScreen();
            System.out.println("--- Payment Management Menu ---");
            System.out.println("1. Add Payment");
            System.out.println("2. View Payments");
            System.out.println("3. Update Payment");
            System.out.println("4. Delete Payment");
            System.out.println("5. Exit"); // Back to Main Menu
            
            choice = promptMenuChoice("Your choice (1-5): ");

            switch (choice) {
                case 1: addPayment(); break;
                case 2: viewPayments(); break;
                case 3: updatePayment(); break;
                case 4: deletePayment(); break;
                case 5: return; // Back to Admin Main Menu
            }
        } while (true);
    }

    /**
     * Helper method to calculate and display the unpaid balance for all loans.
     * Uses SAFE casting (getIntFromObject) to prevent ClassCastException.
     */
    private void viewUnpaidLoans() {
        System.out.println("\n--- 💸 Unpaid Loans & Balances ---");
        
        // SQL to calculate Total Paid and Remaining Balance
        String sql = "SELECT " +
                     "c.c_id, u.u_name, c.loan_amount, " +
                     "SUM(IFNULL(p.p_amount, 0)) AS total_paid, " +
                     "(c.loan_amount - SUM(IFNULL(p.p_amount, 0))) AS remaining_balance " +
                     "FROM contract_tbl c " +
                     "JOIN user_tbl u ON c.u_id = u.u_id " +
                     "LEFT JOIN payment_tbl p ON c.c_id = p.c_id " +
                     "GROUP BY c.c_id " +
                     "HAVING remaining_balance > 0"; // Only show contracts where balance is > 0
        
        List<Map<String, Object>> unpaidContracts = dbConfig.fetchRecords(sql);
        
        if (unpaidContracts.isEmpty()) {
            System.out.println("✅ All active contracts appear to be fully paid or none exist.");
            return;
        }

        System.out.printf("%-5s | %-20s | %-10s | %-10s | %-15s\n", 
                             "ID", "Debtor Name", "Original", "Paid", "**Balance**");
        System.out.println("------------------------------------------------------------------");
        
        for (Map<String, Object> contract : unpaidContracts) {
            
            int cId = (int) contract.get("c_id");
            String uName = (String) contract.get("u_name");
            
            // Use safe helper to handle Integer or Long returned by SQLite SUM/Calculation
            int loanAmount = getIntFromObject(contract.get("loan_amount"));
            int totalPaid = getIntFromObject(contract.get("total_paid"));
            int remainingBalance = getIntFromObject(contract.get("remaining_balance"));

            System.out.printf("%-5d | %-20s | %-10d | %-10d | %-15d\n", 
                cId,
                uName,
                loanAmount,
                totalPaid,
                remainingBalance
            );
        }
        System.out.println("------------------------------------------------------------------");
    }

    /**
     * Handles adding a new payment record to payment_tbl.
     * Displays unpaid loans first.
     */
    private void addPayment() {
        clearScreen();
        System.out.println("--- Add New Payment ---");
        
        // 1. Show unpaid loans
        viewUnpaidLoans();
        
        // 2. Get Contract ID
        int cId = -1;
        while (cId == -1) {
            System.out.print("Enter Contract ID (c_id) for the payment (select from list above): ");
            try {
                cId = scanner.nextInt();
                scanner.nextLine(); 
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a number for Contract ID.");
                scanner.nextLine();
                cId = -1;
            }
        }

        // 3. Get Payment Date
        System.out.print("Enter Payment Date (YYYY-MM-DD): ");
        String pDate = scanner.nextLine();
        
        // 4. Get Payment Amount
        double amount = -1.0;
        while (amount < 0) {
            System.out.print("Enter Payment Amount (p_amount, e.g., 500): ");
            try {
                amount = scanner.nextDouble();
                scanner.nextLine(); // Consume newline
                if (amount < 0) {
                    System.out.println("Amount cannot be negative.");
                }
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a numerical amount.");
                scanner.nextLine();
                amount = -1.0; 
            }
        }
        int finalAmount = (int) amount;

        // 5. Insert into DB
        String sql = "INSERT INTO payment_tbl (c_id, p_date, p_amount) VALUES (?, ?, ?)";
        int newId = dbConfig.addRecordAndReturnKey(sql, cId, pDate, finalAmount);
        
        if (newId != -1) {
            System.out.println("\n✅ Payment added successfully! Payment ID: " + newId);
        } else {
            System.out.println("\n❌ Failed to add payment. Check database logs or ensure Contract ID exists.");
        }
        System.out.print("\nPress ENTER to continue...");
        scanner.nextLine();
    }
    
    /**
     * Handles viewing all payment records.
     */
    private void viewPayments() {
        clearScreen();
        System.out.println("--- All Payment Records ---");
        
        String sql = "SELECT p_id, c_id, p_date, p_amount FROM payment_tbl";

        List<Map<String, Object>> payments = dbConfig.fetchRecords(sql);
        
        if (payments.isEmpty()) {
            System.out.println("No payments found in the database.");
            return;
        }

        System.out.printf("%-5s | %-12s | %-12s | %-10s\n", 
                             "ID", "Contract ID", "Date", "Amount");
        System.out.println("--------------------------------------------------");
        
        for (Map<String, Object> payment : payments) {
            
            System.out.printf("%-5d | %-12d | %-12s | %-10d\n", 
                (int) payment.get("p_id"),
                (int) payment.get("c_id"),
                (String) payment.get("p_date"),
                getIntFromObject(payment.get("p_amount"))
            );
        }
        System.out.print("\nPress ENTER to continue...");
        scanner.nextLine();
    }
    
    /**
     * Handles updating an existing payment record's date or amount.
     */
    private void updatePayment() {
        clearScreen();
        System.out.println("--- Update Existing Payment ---");
        viewPayments(); // Show current payments
        
        System.out.print("\nEnter Payment ID (p_id) to update: ");
        int idToUpdate;
        try {
            idToUpdate = scanner.nextInt();
            scanner.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid input for ID.");
            scanner.nextLine();
            return;
        }
        
        String fetchSql = "SELECT p_date, p_amount FROM payment_tbl WHERE p_id = ?";
        List<Map<String, Object>> records = dbConfig.fetchRecords(fetchSql, idToUpdate);
        
        if (records.isEmpty()) {
            System.out.println("Payment ID " + idToUpdate + " not found.");
            System.out.print("\nPress ENTER to continue...");
            scanner.nextLine();
            return;
        }
        
        Map<String, Object> currentPayment = records.get(0);
        
        // 1. Update Date
        String currentDate = (String) currentPayment.get("p_date");
        System.out.print("Enter new Payment Date (Current: " + currentDate + ". Leave blank to keep current): ");
        String newDateInput = scanner.nextLine().trim();
        String finalDate = newDateInput.isEmpty() ? currentDate : newDateInput;

        // 2. Update Amount
        int currentAmount = getIntFromObject(currentPayment.get("p_amount"));
        int newAmount = currentAmount;
        
        System.out.print("Enter new Payment Amount (Current: " + currentAmount + ". Enter 0 to skip, or the full new amount): ");
        try {
            double inputAmount = scanner.nextDouble(); 
            scanner.nextLine(); // Consume newline
            if (inputAmount != 0) {
                newAmount = (int) inputAmount;
            }
        } catch (InputMismatchException e) {
            System.out.println("Invalid input for amount. Keeping current amount.");
            scanner.nextLine();
        }

        // 3. Execute Update
        String sql = "UPDATE payment_tbl SET p_date = ?, p_amount = ? WHERE p_id = ?";
        boolean success = dbConfig.updateRecord(sql, finalDate, newAmount, idToUpdate) > 0;
        
        if (success) {
            System.out.println("\n✅ Payment ID " + idToUpdate + " updated successfully!");
            System.out.println("    New Date: " + finalDate);
            System.out.println("    New Amount: " + newAmount);
        } else {
            System.out.println("\n❌ Failed to update payment. Check if ID exists or database logs.");
        }
        System.out.print("\nPress ENTER to continue...");
        scanner.nextLine();
    }
    
    /**
     * Handles deleting a payment record.
     */
    private void deletePayment() {
        clearScreen();
        System.out.println("--- Delete Payment ---");
        viewPayments(); // Show current payments
        
        System.out.print("\nEnter Payment ID (p_id) to delete: ");
        int idToDelete;
        try {
            idToDelete = scanner.nextInt();
            scanner.nextLine();
        } catch (InputMismatchException e) {
            System.out.println("Invalid input for ID.");
            scanner.nextLine();
            return;
        }

        // Confirmation
        System.out.print("Are you sure you want to delete Payment ID " + idToDelete + "? (yes/no): ");
        String confirmation = scanner.nextLine().trim().toLowerCase();
        
        if (confirmation.equals("yes")) {
            String sql = "DELETE FROM payment_tbl WHERE p_id = ?";
            boolean success = dbConfig.deleteRecord(sql, idToDelete) > 0;
            
            if (success) {
                System.out.println("\n✅ Payment ID " + idToDelete + " deleted successfully!");
            } else {
                System.out.println("\n❌ Failed to delete payment. Check if ID exists.");
            }
        } else {
            System.out.println("\nDeletion cancelled.");
        }
        System.out.print("\nPress ENTER to continue...");
        scanner.nextLine();
    }
}
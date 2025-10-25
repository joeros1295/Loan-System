package admin;

import config.config;
import java.util.InputMismatchException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Handles all functionalities for the Admin role,
 * primarily focused on managing services and user contracts.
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
    
    // Helper to clear the screen (copied from Main.java)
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
     * Displays the main Admin Menu and delegates to the appropriate management method.
     */
    public void runMenu() {
        int choice;
        do {
            clearScreen();
            System.out.println("--- Admin Main Menu (ID: " + currentUserId + ") ---");
            System.out.println("1. Manage Loan Services");
            System.out.println("2. Manage User Contracts");
            System.out.println("3. Log Out");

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
                        System.out.println("Logging out from Admin Panel...");
                        return; // Exit the method and return to Main's authentication loop
                    default:
                        System.out.println("Invalid choice. Please select 1, 2, or 3.");
                }
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a number.");
                scanner.nextLine(); // Consume the invalid input
            }
        } while (true);
    }

    // =========================================================================
    // --- 1. SERVICE MANAGEMENT ---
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
        // CHANGED: Selected s_description instead of loan_amount
        String sql = "SELECT s_id, s_name, s_description FROM service_tbl";
        List<Map<String, Object>> services = dbConfig.fetchRecords(sql);
        
        if (services.isEmpty()) {
            System.out.println("No services found in the database.");
            return;
        }

        // CHANGED: Column headers reflect s_description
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
        
        // CHANGED: Prompt for description
        System.out.print("Enter Service Description: ");
        String description = scanner.nextLine();
        
        // CHANGED: Updated SQL to use s_description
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
        
        // CHANGED: Prompt for new description
        System.out.print("Enter new Service Description (Leave blank to keep current): ");
        String newDescription = scanner.nextLine();
        
        // Fetch current data to construct the update query only with changes
        // CHANGED: Fetching s_description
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
        // CHANGED: Logic for description
        String finalDescription = newDescription.isEmpty() ? (String) currentService.get("s_description") : newDescription;


        // CHANGED: Updated SQL to use s_description
        String sql = "UPDATE service_tbl SET s_name = ?, s_description = ? WHERE s_id = ?";
        // FIX: The updateRecord method likely returns int (rows affected), so we check if > 0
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

        // Confirmation (using text prompt instead of alert/confirm)
        System.out.print("Are you sure you want to delete Service ID " + idToDelete + "? (yes/no): ");
        String confirmation = scanner.nextLine().trim().toLowerCase();
        
        if (confirmation.equals("yes")) {
            String sql = "DELETE FROM service_tbl WHERE s_id = ?";
            // FIX: The deleteRecord method likely returns int (rows affected), so we check if > 0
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
    // --- 2. CONTRACT MANAGEMENT ---
    // =========================================================================
    
    private void manageContractsMenu() {
        int choice;
        do {
            clearScreen();
            System.out.println("--- Contract Management Menu ---");
            // Standardized Menu Options
            System.out.println("1. Add Contract");
            System.out.println("2. View Contracts");
            System.out.println("3. Update Contract"); // RENAMED menu option
            System.out.println("4. Delete Contract");
            System.out.println("5. Exit"); // Back to Main Menu
            
            choice = promptMenuChoice("Your choice (1-5): ");

            switch (choice) {
                case 1: addContract(); break;
                case 2: viewContracts(); break;
                case 3: updateContract(); break; // RENAMED method call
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

        // NEW: Collect Loan Amount
        double amount = -1.0;
        while (amount < 0) {
            System.out.print("Enter Loan Amount for Contract (e.g., 5000): ");
            try {
                // Since the database column is INTEGER, we read a double and cast it later to handle inputs like 5000.00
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
        
        // Cast to int for storage as the database column is INTEGER
        int finalAmount = (int) amount;


        // Collect dates (using simple string input for date handling)
        System.out.print("Enter Contract Start Date (YYYY-MM-DD): ");
        String startDate = scanner.nextLine();
        System.out.print("Enter Contract End Date (YYYY-MM-DD): ");
        String endDate = scanner.nextLine();

        // Default status for new contract
        String status = "Active";
        
        // UPDATED SQL: Added loan_amount (using correct column name)
        String sql = "INSERT INTO contract_tbl (u_id, s_id, loan_amount, contract_start_date, contract_end_date, contract_status) VALUES (?, ?, ?, ?, ?, ?)";
        // UPDATED dbConfig call: Added finalAmount (as int)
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
        
        // SQL JOIN to fetch user name and service name along with contract details
        // UPDATED SQL: Added c.loan_amount (using correct column name)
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

        // FIX: Adjusted printf header to include Amount column
        System.out.printf("%-5s | %-20s | %-20s | %-10s | %-12s | %-12s | %-15s\n", 
                          "ID", "Debtor Name", "Service Name", "Amount", "Start Date", "End Date", "Status");
        // FIX: Adjusted separator length
        System.out.println("----------------------------------------------------------------------------------------------------------------");
        
        for (Map<String, Object> contract : contracts) {
            int amount = 0; // Default to 0 if null
            // FIX: Safely retrieve amount, handling possible NULL values from the database
            Object amountObj = contract.get("loan_amount");
            if (amountObj != null) {
                // Since the database column is INTEGER, we cast to Integer first, then extract the int value.
                if (amountObj instanceof Integer) {
                    amount = (Integer) amountObj;
                } else if (amountObj instanceof Long) {
                    // Handle case where SQLite might return a long for INTEGER type
                    amount = ((Long) amountObj).intValue();
                }
                // Note: If the database returned a Double (REAL), this would need further handling, 
                // but based on your schema (INTEGER), this should cover the common cases.
            }
            
            // FIX: Adjusted printf body: Added amount using %-10d (for integer format)
            System.out.printf("%-5d | %-20s | %-20s | %-10d | %-12s | %-12s | %-15s\n", 
                (int) contract.get("c_id"),
                (String) contract.get("u_name"),
                (String) contract.get("s_name"),
                amount,
                (String) contract.get("contract_start_date"),
                (String) contract.get("contract_end_date"),
                (String) contract.get("contract_status")
            );
        }
        System.out.print("\nPress ENTER to continue...");
        scanner.nextLine();
    }
    
    // RENAMED method from updateContractStatus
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
        
        // Fetch current contract details
        // UPDATED SQL: Using correct column name loan_amount
        String fetchSql = "SELECT loan_amount, contract_status FROM contract_tbl WHERE c_id = ?";
        List<Map<String, Object>> records = dbConfig.fetchRecords(fetchSql, idToUpdate);
        
        if (records.isEmpty()) {
            System.out.println("Contract ID " + idToUpdate + " not found.");
            System.out.print("\nPress ENTER to continue...");
            scanner.nextLine();
            return;
        }
        
        Map<String, Object> currentContract = records.get(0);

        // NEW: Update Amount
        int currentAmount = 0;
        Object amountObj = currentContract.get("loan_amount");
        if (amountObj != null) {
             if (amountObj instanceof Integer) {
                 currentAmount = (Integer) amountObj;
             } else if (amountObj instanceof Long) {
                 currentAmount = ((Long) amountObj).intValue();
             }
        }
        
        int newAmount = currentAmount;
        
        System.out.print("Enter new Loan Amount (Current: " + currentAmount + ". Enter 0 to skip, or the full new amount): ");
        try {
            // Read as double first to allow for decimal input, then cast to int for DB storage.
            // If user enters 0, we don't change the amount (currentAmount is preserved in newAmount).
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

        // UPDATED SQL: Set both status and loan_amount (using correct column name)
        String sql = "UPDATE contract_tbl SET contract_status = ?, loan_amount = ? WHERE c_id = ?";
        // FIX: Passing newAmount (int)
        boolean success = dbConfig.updateRecord(sql, finalStatus, newAmount, idToUpdate) > 0;
        
        if (success) {
            System.out.println("\n✅ Contract ID " + idToUpdate + " details updated successfully!");
            System.out.println("   New Amount: " + newAmount);
            System.out.println("   New Status: " + finalStatus);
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
            // FIX: The deleteRecord method likely returns int (rows affected), so we check if > 0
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
}

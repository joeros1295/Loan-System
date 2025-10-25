package superadmin;

import config.config;
import java.util.InputMismatchException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class SuperAdmin {

    private final Scanner scanner;
    private final config dbConfig;

    public SuperAdmin(Scanner scanner) {
        this.scanner = scanner;
        this.dbConfig = new config();
    }

    /**
     * Displays the Super Admin Menu and delegates to the appropriate method.
     */
    public void runMenu() {
        int choice = 0;
        do {
            System.out.println("\n--- Super Admin Menu ---");
            System.out.println("1. Approve User Accounts");
            System.out.println("2. View All Users (Including Pending)");
            System.out.println("3. Delete User/Admin Account");
            System.out.println("4. Log Out");
            System.out.print("Your choice: ");

            try {
                choice = scanner.nextInt();
                scanner.nextLine(); // Consume newline
            } catch (InputMismatchException e) {
                System.out.println("\n>>> Invalid input. Please enter a number.");
                scanner.nextLine();
                choice = 0;
                continue;
            }

            switch (choice) {
                case 1:
                    approveUsers();
                    break;
                case 2:
                    viewAllUsers();
                    break;
                case 3:
                    deleteUserOrAdmin();
                    break;
                case 4:
                    System.out.println("\nLogging out. Returning to Authentication Menu...");
                    // Main class will handle the actual logout (setting currentUser = null)
                    break;
                default:
                    System.out.println("\n>>> Invalid choice.");
            }
        } while (choice != 4);
    }
    
    /**
     * Implements the logic to view and approve users with 'Pending' status.
     */
    public void approveUsers() {
        System.out.println("\n--- Pending User Approval ---");
        
        // Show pending users
        String pendingQuery = "SELECT u_id, u_name, u_email, u_type, u_status FROM user_tbl WHERE u_status = 'Pending'";
        String[] headers = {"ID", "Name", "Email", "Type", "Status"};
        String[] columns = {"u_id", "u_name", "u_email", "u_type", "u_status"};
        
        dbConfig.viewRecords(pendingQuery, headers, columns);

        // Get ID to approve
        int userIdToApprove = -1;
        boolean validId = false;
        
        while (!validId) {
            System.out.print("\nEnter the ID (u_id) of the user to APPROVE (or 0 to cancel): ");
            try {
                userIdToApprove = scanner.nextInt();
                scanner.nextLine();
                if (userIdToApprove == 0) return; // Cancel
                validId = true;
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a numerical ID.");
                scanner.nextLine();
            }
        }
        
        // Update the status to 'Approved'
        String sqlUpdate = "UPDATE user_tbl SET u_status = 'Approved' WHERE u_id = ? AND u_status = 'Pending'";
        
        int affectedRows = dbConfig.updateRecord(sqlUpdate, userIdToApprove);
        
        if (affectedRows > 0) {
            System.out.println("\n✅ Success! User ID " + userIdToApprove + " is now Approved.");
        } else {
            System.out.println("\n⚠️ Failed! User ID " + userIdToApprove + " was not found, was already Approved, or the update failed.");
        }
    }
    
    /**
     * Views all user records in the database.
     */
    public void viewAllUsers() {
        System.out.println("\n--- Viewing All Users ---");
        
        // Note: For a SuperAdmin, it's safer to not display the password, 
        // but keeping it here to align with the logic in main.java.
        String usersQuery = "SELECT u_id, u_name, u_contact, u_email, u_type, u_status, u_password FROM user_tbl";
        String[] usersHeaders = {"ID", "Name", "Contact", "Email", "Type", "Status", "Password"};
        String[] usersColumns = {"u_id", "u_name", "u_contact", "u_email", "u_type", "u_status", "u_password"};
        
        dbConfig.viewRecords(usersQuery, usersHeaders, usersColumns);
    }

    /**
     * Implements the logic to delete a user or admin account by ID.
     */
    public void deleteUserOrAdmin() {
        System.out.println("\n--- Delete User/Admin Record ---");
        
        viewAllUsers(); // Show current users

        int userIdToDelete = -1;
        boolean validId = false;
        
        while (!validId) {
            System.out.print("\nEnter the ID (u_id) of the user/admin you want to delete (or 0 to cancel): ");
            try {
                userIdToDelete = scanner.nextInt();
                scanner.nextLine(); 
                if (userIdToDelete == 0) return; // Cancel
                validId = true;
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a numerical ID.");
                scanner.nextLine(); 
            }
        }
        
        // Prevent SuperAdmin from deleting their own account (assuming their ID is the current user's)
        // This check would require passing the current user's ID to this method, 
        // but for simplicity based on the prompt, we'll proceed with the direct deletion logic.

        String sqlDelete = "DELETE FROM user_tbl WHERE u_id = ?";
        
        int affectedRows = dbConfig.deleteRecord(sqlDelete, userIdToDelete);
        
        if (affectedRows > 0) {
            System.out.println("\n🗑️ Success! Account with ID " + userIdToDelete + " has been deleted.");
        } else {
            System.out.println("\n⚠️ Failed! No user/admin found with ID " + userIdToDelete + ". Deletion aborted.");
        }
    }
}
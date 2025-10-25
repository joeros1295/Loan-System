package main;

import java.util.List;
import java.util.Map;
import java.util.Scanner;
import config.config; // Assuming your config file is in a package named 'config'
import superadmin.SuperAdmin; // Import the SuperAdmin class
import admin.Admin; // <-- REQUIRED: Import the Admin class

/**
 * Main application class for the Loan Management System.
 * Handles user authentication and menu navigation.
 */
public class Main {
    
    // Scanner and Database Config are instantiated once for the application
    private static final Scanner SCANNER = new Scanner(System.in);
    private static final config DB_CONFIG = new config();

    // Current user session data
    private static int currentUserId = -1;
    private static String currentUserType = "";
    
    // --- Console Input Helpers ---

    private String prompt(String message) {
        System.out.print(message);
        return SCANNER.nextLine();
    }
    
    private int promptInt(String message) {
        while (true) {
            try {
                System.out.print(message);
                String input = SCANNER.nextLine();
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a number.");
            }
        }
    }
    
    private void clearScreen() {
        // Simple way to separate menu prints in the console
        // FIX: Replaced String.repeat(50) with a Java 8-compatible loop using StringBuilder.
        StringBuilder separator = new StringBuilder();
        for (int i = 0; i < 50; i++) {
            separator.append("-");
        }
        System.out.println("\n" + separator.toString() + "\n");
    }

    // --- Main Authentication Menu Logic ---

    /**
     * Presents the main authentication menu (Login/Register).
     */
    public void authenticationMenu() {
        int choice;
        do {
            clearScreen();
            System.out.println("--- Authentication Menu ---");
            System.out.println("1. Log In");
            System.out.println("2. Register New User (Debtor/Admin)");
            System.out.println("3. Exit Program");
            
            choice = promptInt("Your choice: ");
            clearScreen();

            switch (choice) {
                case 1:
                    loginUser();
                    // If login is successful, this loop breaks and moves to the user menu
                    if (currentUserId != -1) return; 
                    break;
                case 2:
                    registerNewUser();
                    break;
                case 3:
                    System.out.println("Exiting application. Goodbye!");
                    break;
                default:
                    System.out.println("Invalid choice. Please select 1, 2, or 3.");
            }
        } while (choice != 3);
    }
    
    /**
     * Handles user login process.
     */
    private void loginUser() {
        System.out.println("--- User Log In ---");
        String email = prompt("Enter email address: ");
        String password = prompt("Enter password: ");

        Map<String, Object> userData = DB_CONFIG.checkLogin(email, password);

        // --- FIX: Handle null case immediately before accessing userData ---
        if (userData == null) {
            System.out.println("\nLogin Failed. Invalid email or password.");
            return; // Exit the method and return to the authentication loop
        }
        
        // If we reach here, userData is guaranteed to be NOT null (login successful)
        
        // Check if the account is approved
        String status = (String) userData.get("u_status");
        
        if (status != null && status.equalsIgnoreCase("Pending")) {
            System.out.println("\n❌ Login Failed: Your account is currently PENDING approval by a Super Admin.");
            return; // Return to authentication menu
        }
        
        // Login successful and Approved (or not pending)
        currentUserId = (int) userData.get("u_id");
        currentUserType = (String) userData.get("u_type");
        System.out.println("\nLogin Successful! Welcome, " + currentUserType + " User ID: " + currentUserId);
        
        // Immediately navigate to the appropriate menu
        if (currentUserType.equalsIgnoreCase("Super Admin")) {
            superAdminMenu(); 
        } else if (currentUserType.equalsIgnoreCase("Admin")) {
            adminMenu();
        } else if (currentUserType.equalsIgnoreCase("Debtor")) {
            debtorMenu();
        }
        
        // Reset session data on logout/exit from user menu
        currentUserId = -1;
        currentUserType = "";
    }

    /**
     * Handles new user registration process (Admin or Debtor).
     */
    private void registerNewUser() {
        System.out.println("--- New User Registration ---");
        String uFname = prompt("Enter full name: ");
        String uContact = prompt("Enter contact number: ");
        String uEmail;
        
        // --- Email Validation Loop ---
        do {
            uEmail = prompt("Enter email address: ");
            
            // Check if email exists using fetchRecords
            String emailCheckSql = "SELECT u_id FROM user_tbl WHERE u_email = ?";
            List<Map<String, Object>> existingUsers = DB_CONFIG.fetchRecords(emailCheckSql, uEmail);

            if (!existingUsers.isEmpty()) {
                System.out.println("⚠️ Email already registered. Please use another email address.");
            } else {
                break; // Email is unique, proceed
            }
        } while (true);

        String uPass = prompt("Create a password: ");
        
        String uType = "";
        int roleChoice = promptInt("Select your desired role:\n1. Admin\n2. Debtor\nYour choice (1 or 2): ");

        if (roleChoice == 1) {
            uType = "Admin";
        } else if (roleChoice == 2) {
            uType = "Debtor";
        } else {
            System.out.println("Invalid role choice. Registration cancelled.");
            return;
        }

        // --- IMPORTANT FIX: Added u_status column and the 'Pending' status to the SQL query. ---
        String uStatus = "Pending";
        String sql = "INSERT INTO user_tbl (u_name, u_contact, u_email, u_password, u_type, u_status) VALUES (?, ?, ?, ?, ?, ?)";
        
        // Use addRecordAndReturnKey to get the new user's ID
        int newUserId = DB_CONFIG.addRecordAndReturnKey(sql, uFname, uContact, uEmail, uPass, uType, uStatus);
        
        if (newUserId != -1) {
            System.out.println("\nRegistration successful!");
            System.out.println("New User ID: " + newUserId + " | Role: " + uType);
            System.out.println("Your account is **PENDING** approval by a Super Admin. You cannot log in yet."); // New message
        } else {
            // Note: The specific database error message (SQL Execution Error...) is printed by config.java
            System.out.println("\nRegistration failed. Please check the database connection or logs.");
        }
    }

    // --- User Menus ---
    
    /**
     * Delegates control to the SuperAdmin class for menu operations.
     */
    private void superAdminMenu() {
        clearScreen();
        System.out.println("--- Welcome to Super Admin Panel (User ID: " + currentUserId + ") ---");
        // Instantiate the SuperAdmin class and run its menu
        SuperAdmin superAdminApp = new SuperAdmin(SCANNER);
        superAdminApp.runMenu();
        // Control returns here when the user chooses "Log Out" inside SuperAdmin.runMenu()
    }
    
    /**
     * Menu for Admin users.
     * Delegates control to the Admin class.
     */
    private void adminMenu() {
        clearScreen();
        // Instantiate the Admin class and run its main menu
        Admin adminApp = new Admin(SCANNER, currentUserId);
        adminApp.runMenu();
        // Control returns here when the user chooses "Log Out" inside Admin.runMenu()
    }
    
    /**
     * Menu for Debtor users.
     */
    private void debtorMenu() {
        int choice;
        do {
            clearScreen();
            System.out.println("--- Debtor Menu (User ID: " + currentUserId + ") ---");
            System.out.println("1. View My Loans");
            System.out.println("2. Request New Loan");
            System.out.println("3. Log Out");
            
            choice = promptInt("Your choice: ");
            
            if (choice == 3) {
                System.out.println("Logging out...");
                break; 
            } else {
                System.out.println("Functionality not yet implemented.");
            }
        } while (true);
    }

    // --- Main Method ---

    public static void main(String[] args) {
        Main app = new Main();
        app.authenticationMenu();
    }
}

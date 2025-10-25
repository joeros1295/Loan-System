package debtor;

import config.config;
import java.util.InputMismatchException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class Debtor {

    private final Scanner scanner;
    private final config dbConfig;
    private final int currentUserId; // Current Debtor's ID

    public Debtor(Scanner scanner, int currentUserId) {
        this.scanner = scanner;
        this.dbConfig = new config();
        this.currentUserId = currentUserId;
    }

    /**
     * Displays the Debtor Menu and handles the options.
     */
    public void runMenu() {
        int choice = 0;
        
        do {
            System.out.println("\n--- Debtor Menu (Client) ---");
            System.out.println("1. Apply for a New Loan");
            System.out.println("2. View My Loan Details (WIP)");
            System.out.println("3. Make a Payment (WIP)");
            System.out.println("4. Log Out");
            System.out.print("Your choice: ");

            try {
                choice = scanner.nextInt();
                scanner.nextLine(); 
            } catch (InputMismatchException e) {
                System.out.println("\n>>> Invalid input. Please enter a number.");
                scanner.nextLine();
                choice = 0; 
                continue;
            }
            
            switch (choice) {
                case 1:
                    applyForLoan();
                    break;
                case 2:
                case 3:
                    System.out.println("Functionality for this option is not yet implemented.");
                    break;
                case 4:
                    System.out.println("\nLogging out. Returning to Authentication Menu...");
                    break;
                default:
                    System.out.println("\n>>> Invalid choice.");
            }
        } while (choice != 4);
    }
    
    /**
     * 1. Debtor applies for a new loan.
     */
    public void applyForLoan() {
        System.out.println("\n--- Loan Application Form ---");
        
        // This part would typically pull the debtor's info from user_tbl 
        // to display, but we'll collect the loan-specific info.
        
        System.out.println("Your User ID: " + currentUserId); 

        System.out.print("Enter desired Loan Type (e.g., Personal, Car, Home): ");
        String loanType = scanner.nextLine();

        double loanAmount = 0.0;
        boolean validAmount = false;
        while (!validAmount) {
            System.out.print("Enter desired Loan Amount: ");
            try {
                loanAmount = scanner.nextDouble();
                scanner.nextLine();
                validAmount = true;
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a valid number for the amount.");
                scanner.nextLine();
            }
        }
        
        // Assuming loan_application_tbl has columns: la_id, u_id, la_type, la_amount, la_status
        String sql = "INSERT INTO loan_application_tbl(u_id, la_type, la_amount, la_status) VALUES(?, ?, ?, ?)";
        
        // Initial status for a new application from Debtor
        String applicationStatus = "Submitted"; 
        
        dbConfig.addRecord(sql, currentUserId, loanType, loanAmount, applicationStatus);
        System.out.println("\n✅ Your loan application has been submitted successfully (Status: Submitted).");
    }
}
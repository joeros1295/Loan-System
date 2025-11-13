package config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles all database connection and CRUD (Create, Read, Update, Delete) operations.
 * Uses SQLite.
 */
public class config {

    private Connection connectDB() {
        // SQLite URL for your database file
        String url = "jdbc:sqlite:LoanDB.db";
        Connection conn = null;
        try {
            // Load the SQLite JDBC driver
            Class.forName("org.sqlite.JDBC");
            conn = DriverManager.getConnection(url);
            // System.out.println("Connection Successful");
        } catch (ClassNotFoundException e) {
            // CRITICAL: Throw a runtime exception if the driver is missing (the root error)
            System.err.println("Driver not found: " + e.getMessage());
            throw new RuntimeException("SQLite JDBC Driver not found. Please ensure the library is included.", e);
        } catch (SQLException e) {
            // CRITICAL: Throw a runtime exception if connection fails
            System.err.println("Connection Error: " + e.getMessage());
            throw new RuntimeException("Failed to connect to the database 'LoanDB.db'.", e);
        }
        return conn;
    }
    
    // NEW: Method to test connection and create tables if they don't exist
    /**
     * Attempts to connect and ensures all necessary tables exist.
     * @return true if initialization is successful, false otherwise.
     */
    public boolean initializeDatabase() {
        try (Connection conn = this.connectDB(); Statement stmt = conn.createStatement()) {
            if (conn != null) {
                // System.out.println("Database connection test successful.");

                // SQL to create the user table
                String createUserTable = "CREATE TABLE IF NOT EXISTS user_tbl ("
                        + "u_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + "u_name TEXT NOT NULL, "
                        + "u_contact TEXT, "
                        + "u_email TEXT UNIQUE NOT NULL, "
                        + "u_password TEXT NOT NULL, "
                        + "u_type TEXT NOT NULL, " // e.g., 'Debtor', 'Admin', 'Super Admin'
                        + "u_status TEXT NOT NULL DEFAULT 'Pending'" // e.g., 'Pending', 'Approved'
                        + ");";
                stmt.execute(createUserTable);
                
                // SQL to create the service table (for loan types)
                String createServiceTable = "CREATE TABLE IF NOT EXISTS service_tbl ("
                        + "s_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + "s_name TEXT UNIQUE NOT NULL, "
                        + "s_description TEXT"
                        + ");";
                stmt.execute(createServiceTable);

                // SQL to create the contract table (linking users to services)
                String createContractTable = "CREATE TABLE IF NOT EXISTS contract_tbl ("
                        + "c_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + "u_id INTEGER NOT NULL, " // Debtor ID
                        + "s_id INTEGER NOT NULL, " // Service ID
                        + "loan_amount INTEGER, "
                        + "contract_start_date TEXT, "
                        + "contract_end_date TEXT, "
                        + "contract_status TEXT NOT NULL, " // e.g., 'Active', 'Completed', 'Defaulted'
                        + "FOREIGN KEY (u_id) REFERENCES user_tbl(u_id) ON DELETE CASCADE, "
                        + "FOREIGN KEY (s_id) REFERENCES service_tbl(s_id) ON DELETE RESTRICT"
                        + ");";
                stmt.execute(createContractTable);
                
                // Ensure a Super Admin exists for initial login
                ensureSuperAdminExists(conn);

                return true;
            }
        } catch (RuntimeException e) {
             // Catch the RuntimeExceptions thrown by connectDB()
             System.err.println("Database initialization failed: " + e.getMessage());
        } catch (SQLException e) {
             System.err.println("SQL Error during table creation/check: " + e.getMessage());
        }
        return false;
    }
    
    // NEW: Helper method to ensure the Super Admin account is available
    private void ensureSuperAdminExists(Connection conn) throws SQLException {
        String checkSql = "SELECT COUNT(*) FROM user_tbl WHERE u_type = 'Super Admin'";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(checkSql)) {
            
            if (rs.next() && rs.getInt(1) == 0) {
                // If no Super Admin exists, create a default one
                String insertSql = "INSERT INTO user_tbl (u_name, u_contact, u_email, u_password, u_type, u_status) VALUES (?, ?, ?, ?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                    pstmt.setString(1, "Master Admin");
                    pstmt.setString(2, "000-000-0000");
                    pstmt.setString(3, "super@admin.com");
                    pstmt.setString(4, "admin123");
                    pstmt.setString(5, "Super Admin");
                    pstmt.setString(6, "Approved");
                    pstmt.executeUpdate();
                    System.out.println("Default Super Admin account created (Email: super@admin.com, Pass: admin123)");
                }
            }
        }
    }


    // --- 1. SPECIALIZED ADD METHOD TO RETURN GENERATED PRIMARY KEY (u_id) ---
    /**
     * Executes an INSERT query and returns the generated primary key (like u_id or l_id).
     * This is critical for registration to get the new user's ID.
     * @param sql The SQL INSERT statement.
     * @param params Parameters to set in the prepared statement.
     * @return The generated primary key (usually an int), or -1 on failure.
     */
    public int addRecordAndReturnKey(String sql, Object... params) {
        int generatedKey = -1;
        // The try-with-resources block will close conn and pstmt even if an exception is thrown
        try (Connection conn = this.connectDB();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            // Set parameters
            for (int i = 0; i < params.length; i++) {
                pstmt.setObject(i + 1, params[i]);
            }

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                // Retrieve the auto-generated key
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        generatedKey = rs.getInt(1);
                    }
                }
                System.out.println("\n✅ Record added successfully. ID: " + generatedKey);
            } else {
                System.out.println("❌ Record addition failed. Affected rows: " + affectedRows);
            }

        } catch (SQLException e) {
            System.err.println("SQL Execution Error in addRecordAndReturnKey: " + e.getMessage());
        } catch (RuntimeException e) {
             System.err.println("Connection/Driver Error in addRecordAndReturnKey: " + e.getMessage());
        }
        return generatedKey;
    }
    
    // --- 2. GENERIC ADD METHOD (returns void, for Services/Contracts where ID isn't needed immediately) ---
    /**
     * Executes an INSERT query. Returns void.
     * @param sql The SQL INSERT statement.
     * @param params Parameters to set in the prepared statement.
     */
    public void addRecord(String sql, Object... params) {
        try (Connection conn = this.connectDB();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            // Set parameters
            for (int i = 0; i < params.length; i++) {
                pstmt.setObject(i + 1, params[i]);
            }

            int affectedRows = pstmt.executeUpdate();

            if (affectedRows > 0) {
                System.out.println("\n✅ Record added successfully. Affected rows: " + affectedRows);
            } else {
                System.out.println("❌ Record addition failed. Affected rows: " + affectedRows);
            }

        } catch (SQLException e) {
            System.err.println("SQL Execution Error in addRecord: " + e.getMessage());
        } catch (RuntimeException e) {
             System.err.println("Connection/Driver Error in addRecord: " + e.getMessage());
        }
    }
    
    // --- 3. CHECK LOGIN ---
    /**
     * Checks user credentials and returns user details on success.
     * @param email User's email.
     * @param password User's password.
     * @return A Map containing "u_id", "u_type", and "u_status" on success, or null on failure.
     */
    public Map<String, Object> checkLogin(String email, String password) {
        // FIX: Added u_status to the SELECT clause
        String sql = "SELECT u_id, u_type, u_status FROM user_tbl WHERE u_email = ? AND u_password = ?";
        Map<String, Object> userData = null;

        try (Connection conn = this.connectDB();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
             
            // Connection is guaranteed non-null here, otherwise it throws RuntimeException which is caught below

            pstmt.setString(1, email);
            pstmt.setString(2, password);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    userData = new HashMap<>();
                    userData.put("u_id", rs.getInt("u_id"));
                    userData.put("u_type", rs.getString("u_type"));
                    // FIX: Retrieve u_status as well
                    userData.put("u_status", rs.getString("u_status")); 
                }
            }
        } catch (SQLException e) {
            System.err.println("SQL Execution Error in checkLogin: " + e.getMessage());
        } catch (RuntimeException e) {
             System.err.println("Connection/Driver Error in checkLogin: " + e.getMessage());
        }
        return userData;
    }
    
    // --- 4. VIEW RECORDS (for formatted console output) ---
    /**
     * Executes a SELECT query and prints the results in a formatted table.
     * @param sql The SQL SELECT statement.
     * @param headers Array of table headers for display.
     * @param columns Array of corresponding column names in the database.
     */
    public void viewRecords(String sql, String[] headers, String[] columns) {
        try (Connection conn = this.connectDB();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            // Connection is guaranteed non-null here

            // Header printing
            for (String header : headers) {
                System.out.printf("| %-15s ", header);
            }
            System.out.println("|");
            
            // Separator
            for (int i = 0; i < headers.length; i++) {
                System.out.print("+-----------------");
            }
            System.out.println("+");

            // Data rows
            while (rs.next()) {
                for (String column : columns) {
                    // Fetch data based on column name
                    Object data = rs.getObject(column);
                    // Format data appropriately
                    System.out.printf("| %-15s ", data != null ? data.toString() : "N/A");
                }
                System.out.println("|");
            }

        } catch (SQLException e) {
            System.err.println("SQL Execution Error in viewRecords: " + e.getMessage());
        } catch (RuntimeException e) {
             System.err.println("Connection/Driver Error in viewRecords: " + e.getMessage());
        }
    }
    
    // --- 5. FETCH RECORDS (for programmatic use) ---
    /**
     * Executes a SELECT query with parameters and returns results as a list of maps.
     * @param sql The SQL SELECT statement with '?' placeholders.
     * @param params Parameters to set in the prepared statement.
     * @return List of records, where each record is a Map of column name to value.
     */
    public List<Map<String, Object>> fetchRecords(String sql, Object... params) {
        List<Map<String, Object>> records = new ArrayList<>();
        try (Connection conn = this.connectDB();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            // Connection is guaranteed non-null here

            // Set parameters
            for (int i = 0; i < params.length; i++) {
                pstmt.setObject(i + 1, params[i]);
            }

            try (ResultSet rs = pstmt.executeQuery()) {
                ResultSetMetaData metaData = rs.getMetaData();
                int columnCount = metaData.getColumnCount();

                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    for (int i = 1; i <= columnCount; i++) {
                        String columnName = metaData.getColumnName(i);
                        row.put(columnName, rs.getObject(i));
                    }
                    records.add(row);
                }
            }
        } catch (SQLException e) {
            System.err.println("SQL Execution Error in fetchRecords: " + e.getMessage());
        } catch (RuntimeException e) {
             System.err.println("Connection/Driver Error in fetchRecords: " + e.getMessage());
        }
        return records;
    }

    // --- 6. UPDATE RECORD ---
    /**
     * Executes an UPDATE query.
     * @param sql The SQL UPDATE statement.
     * @param params Parameters to set in the prepared statement.
     * @return The number of rows affected.
     */
    public int updateRecord(String sql, Object... params) {
        int affectedRows = 0;
        try (Connection conn = this.connectDB();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            // Connection is guaranteed non-null here

            // Set parameters
            for (int i = 0; i < params.length; i++) {
                pstmt.setObject(i + 1, params[i]);
            }

            affectedRows = pstmt.executeUpdate();

        } catch (SQLException e) {
            System.err.println("SQL Execution Error in updateRecord: " + e.getMessage());
        } catch (RuntimeException e) {
             System.err.println("Connection/Driver Error in updateRecord: " + e.getMessage());
        }
        return affectedRows;
    }

    // --- 7. DELETE RECORD ---
    /**
     * Executes a DELETE query.
     * @param sql The SQL DELETE statement.
     * @param id The primary key ID of the record to delete.
     * @return The number of rows affected.
     */
    public int deleteRecord(String sql, int id) {
        int affectedRows = 0;
        try (Connection conn = this.connectDB();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            // Connection is guaranteed non-null here

            pstmt.setInt(1, id);
            affectedRows = pstmt.executeUpdate();
            
            if (affectedRows > 0) {
                 System.out.println("✅ Record successfully deleted.");
            } else {
                 System.out.println("⚠️ Deletion failed. No record found.");
            }

        } catch (SQLException e) {
            System.err.println("SQL Execution Error in deleteRecord: " + e.getMessage());
        } catch (RuntimeException e) {
             System.err.println("Connection/Driver Error in deleteRecord: " + e.getMessage());
        }
        return affectedRows;
    }

    // --- 8. EMAIL EXISTS CHECK ---
    /**
     * Checks if a user with the given email already exists in the user_tbl.
     * @param email The email to check.
     * @return true if the email exists, false otherwise.
     */
    public boolean emailExists(String email) {
        String sql = "SELECT COUNT(*) FROM user_tbl WHERE u_email = ?";
        try (Connection conn = this.connectDB();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            // Connection is guaranteed non-null here

            pstmt.setString(1, email);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            System.err.println("SQL Execution Error in emailExists: " + e.getMessage());
        } catch (RuntimeException e) {
             System.err.println("Connection/Driver Error in emailExists: " + e.getMessage());
        }
        return false;
    }
}

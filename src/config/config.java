package config;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class config {

    // ======================= DATABASE CONNECTION =======================
    private Connection connectDB() {
        Connection conn = null;
        try {
            String url = "jdbc:sqlite:CarDB.db";
            conn = DriverManager.getConnection(url);
        } catch (SQLException e) {
            System.out.println("Connection failed: " + e.getMessage());
        }
        return conn;
    }

    // Generic fetch function
    public ResultSet fetchRecord(String sql, Object... values) {
        try {
            Connection conn = connectDB();
            PreparedStatement pstmt = conn.prepareStatement(sql);
            for (int i = 0; i < values.length; i++) {
                pstmt.setObject(i + 1, values[i]);
            }
            return pstmt.executeQuery();
        } catch (SQLException e) {
            System.out.println("Error fetching record: " + e.getMessage());
            return null;
        }
    }

    // ======================= CREATE TABLES =======================
    public void createTables() {
        String usersTable = "CREATE TABLE IF NOT EXISTS tble_user ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "u_username TEXT UNIQUE NOT NULL, "
                + "u_pass TEXT NOT NULL, "
                + "u_role TEXT NOT NULL, "
                + "u_status TEXT NOT NULL DEFAULT 'Approved'"
                + ")";
        String carsTable = "CREATE TABLE IF NOT EXISTS cars ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "car_name TEXT NOT NULL, "
                + "plate_no TEXT, "
                + "status TEXT DEFAULT 'Available', "
                + "available INTEGER NOT NULL DEFAULT 1, "
                + "price_per_day REAL DEFAULT 100.0"
                + ")";
        String rentalTable = "CREATE TABLE IF NOT EXISTS tabl_rental ("
                + "rental_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "customer_id INTEGER NOT NULL, "
                + "car_id INTEGER NOT NULL, "
                + "rent_date TEXT NOT NULL, "
                + "return_date TEXT, "
                + "status TEXT NOT NULL DEFAULT 'Rented', "
                + "FOREIGN KEY(customer_id) REFERENCES tble_user(id), "
                + "FOREIGN KEY(car_id) REFERENCES cars(id)"
                + ")";
        try (Connection conn = connectDB(); Statement stmt = conn.createStatement()) {
            stmt.execute(usersTable);
            stmt.execute(carsTable);
            stmt.execute(rentalTable);
        } catch (SQLException e) {
            System.out.println("Error creating tables: " + e.getMessage());
        }
    }

    // ======================= USER FUNCTIONS =======================
    public void registerUser(String username, String password, String role) {
        String sql = "INSERT INTO tble_user(u_username, u_pass, u_role, u_status) "
                   + "VALUES(?, ?, ?, 'Approved')";
        try (Connection conn = connectDB(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            pstmt.setString(3, role);
            pstmt.executeUpdate();
            System.out.println("User registered successfully as " + role + ".");
        } catch (SQLException e) {
            if (e.getMessage().contains("UNIQUE constraint")) {
                System.out.println("Error: Username already exists.");
            } else {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    public String loginUser(String username, String password) {
        String sql = "SELECT id, u_role, u_status FROM tble_user WHERE u_username=? AND u_pass=?";
        try (ResultSet rs = fetchRecord(sql, username, password)) {
            if (rs != null && rs.next()) {
                if (!rs.getString("u_status").equalsIgnoreCase("Approved")) {
                    System.out.println("Your account is not approved.");
                    return null;
                }
                return rs.getString("u_role") + ":" + rs.getInt("id");
            }
        } catch (SQLException e) {
            System.out.println("Error logging in: " + e.getMessage());
        }
        return null;
    }

    // ======================= CAR FUNCTIONS =======================
    public void addCar(String cname, String plate, String status, double price) {
        String sql = "INSERT INTO cars(car_name, plate_no, status, available, price_per_day) VALUES(?, ?, ?, 1, ?)";
        try (Connection conn = connectDB(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, cname);
            pstmt.setString(2, plate);
            pstmt.setString(3, status);
            pstmt.setDouble(4, price);
            pstmt.executeUpdate();
            System.out.println("Car '" + cname + "' added successfully!");
        } catch (SQLException e) {
            System.out.println("Error adding car: " + e.getMessage());
        }
    }

    public void viewCars() {
        String sql = "SELECT * FROM cars";
        try (ResultSet rs = fetchRecord(sql)) {
            System.out.println("\n--- Car List ---");
            boolean hasCars = false;
            while (rs != null && rs.next()) {
                hasCars = true;
                System.out.println(rs.getInt("id") + ". " +
                        rs.getString("car_name") +
                        " | Plate: " + rs.getString("plate_no") +
                        " | Status: " + rs.getString("status") +
                        " | Price/Day: ₱" + rs.getDouble("price_per_day"));
            }
            if (!hasCars) System.out.println("No cars available.");
        } catch (SQLException e) {
            System.out.println("Error viewing cars: " + e.getMessage());
        }
    }

    public void deleteCar(int carId) {
        String sql = "DELETE FROM cars WHERE id=?";
        try (Connection conn = connectDB(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, carId);
            int rows = pstmt.executeUpdate();
            if (rows > 0) System.out.println("Car deleted successfully!");
            else System.out.println("Car not found.");
        } catch (SQLException e) {
            System.out.println("Error deleting car: " + e.getMessage());
        }
    }

    // ======================= RENTAL FUNCTIONS =======================
    public void rentCar(int carId, int customerId) {
        String checkSql = "SELECT status FROM cars WHERE id=?";
        try (Connection conn = connectDB(); PreparedStatement pstmt = conn.prepareStatement(checkSql)) {
            pstmt.setInt(1, carId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                String status = rs.getString("status");
                if (!status.equalsIgnoreCase("Available")) {
                    System.out.println("Car cannot be rented. Current status: " + status);
                    return;
                }
            } else {
                System.out.println("Car does not exist.");
                return;
            }
        } catch (SQLException e) {
            System.out.println("Error checking car status: " + e.getMessage());
            return;
        }

        String rentSql = "INSERT INTO tabl_rental(customer_id, car_id, rent_date, status) VALUES(?, ?, ?, 'Rented')";
        String updateCarSql = "UPDATE cars SET status='Rented', available=0 WHERE id=?";
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        try (Connection conn = connectDB(); 
             PreparedStatement pstmt1 = conn.prepareStatement(rentSql);
             PreparedStatement pstmt2 = conn.prepareStatement(updateCarSql)) {
            pstmt1.setInt(1, customerId);
            pstmt1.setInt(2, carId);
            pstmt1.setString(3, now);
            pstmt1.executeUpdate();

            pstmt2.setInt(1, carId);
            pstmt2.executeUpdate();
            System.out.println("Car rented successfully!");
        } catch (SQLException e) {
            System.out.println("Error renting car: " + e.getMessage());
        }
    }

    public void returnCar(int customerId) {
        String sql = "SELECT r.rental_id, c.id AS car_id, c.car_name, c.plate_no " +
                     "FROM tabl_rental r JOIN cars c ON r.car_id=c.id " +
                     "WHERE r.customer_id=? AND r.status='Rented'";
        try (Connection conn = connectDB(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, customerId);
            ResultSet rs = pstmt.executeQuery();
            boolean hasRented = false;
            System.out.println("\n--- Your Rented Cars ---");
            while (rs.next()) {
                hasRented = true;
                System.out.println(rs.getInt("car_id") + ". " + rs.getString("car_name") +
                        " | Plate: " + rs.getString("plate_no"));
            }
            if (!hasRented) {
                System.out.println("You have no rented cars.");
                return;
            }
        } catch (SQLException e) {
            System.out.println("Error fetching rented cars: " + e.getMessage());
            return;
        }
    }

    public void returnCar(int carId, int customerId) {
        String checkRentalSql = "SELECT rental_id FROM tabl_rental WHERE car_id=? AND customer_id=? AND status='Rented'";
        int rentalId = -1;
        try (Connection conn = connectDB(); PreparedStatement pstmt = conn.prepareStatement(checkRentalSql)) {
            pstmt.setInt(1, carId);
            pstmt.setInt(2, customerId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) rentalId = rs.getInt("rental_id");
            else {
                System.out.println("You have not rented this car or it's already returned.");
                return;
            }
        } catch (SQLException e) {
            System.out.println("Error checking rental: " + e.getMessage());
            return;
        }

        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String updateRental = "UPDATE tabl_rental SET return_date=?, status='Returned' WHERE rental_id=?";
        String updateCar = "UPDATE cars SET status='Available', available=1 WHERE id=?";
        try (Connection conn = connectDB(); PreparedStatement pstmt1 = conn.prepareStatement(updateRental);
             PreparedStatement pstmt2 = conn.prepareStatement(updateCar)) {
            pstmt1.setString(1, now);
            pstmt1.setInt(2, rentalId);
            pstmt1.executeUpdate();

            pstmt2.setInt(1, carId);
            pstmt2.executeUpdate();
            System.out.println("Car returned successfully!");
        } catch (SQLException e) {
            System.out.println("Error returning car: " + e.getMessage());
        }
    }

    public void viewRentals(int customerId) {
        String sql = "SELECT r.rental_id, c.car_name, c.plate_no, r.rent_date, r.return_date, r.status " +
                     "FROM tabl_rental r JOIN cars c ON r.car_id=c.id " +
                     "WHERE r.customer_id=? ORDER BY r.rental_id";
        try (Connection conn = connectDB(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, customerId);
            ResultSet rs = pstmt.executeQuery();
            System.out.println("\n--- Your Rentals ---");
            boolean hasRentals = false;
            while (rs.next()) {
                hasRentals = true;
                System.out.println("Rental ID: " + rs.getInt("rental_id") +
                        " | Car: " + rs.getString("car_name") +
                        " | Plate: " + rs.getString("plate_no") +
                        " | Rented On: " + rs.getString("rent_date") +
                        " | Return On: " + (rs.getString("return_date") == null ? "-" : rs.getString("return_date")) +
                        " | Status: " + rs.getString("status"));
            }
            if (!hasRentals) System.out.println("No rentals found.");
        } catch (SQLException e) {
            System.out.println("Error fetching rentals: " + e.getMessage());
        }
    }

    public void viewRentalHistory() {
        String sql = "SELECT r.rental_id, u.u_username, c.car_name, c.plate_no, r.rent_date, r.return_date, r.status " +
                     "FROM tabl_rental r JOIN cars c ON r.car_id=c.id JOIN tble_user u ON r.customer_id=u.id ORDER BY r.rental_id";
        try (Connection conn = connectDB(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            ResultSet rs = pstmt.executeQuery();
            System.out.println("\n--- Rental History ---");
            boolean hasHistory = false;
            while (rs.next()) {
                hasHistory = true;
                System.out.println("Rental ID: " + rs.getInt("rental_id") +
                        " | User: " + rs.getString("u_username") +
                        " | Car: " + rs.getString("car_name") +
                        " | Plate: " + rs.getString("plate_no") +
                        " | Rented On: " + rs.getString("rent_date") +
                        " | Returned On: " + (rs.getString("return_date") == null ? "-" : rs.getString("return_date")) +
                        " | Status: " + rs.getString("status"));
            }
            if (!hasHistory) System.out.println("No rental history found.");
        } catch (SQLException e) {
            System.out.println("Error fetching rental history: " + e.getMessage());
        }
    }

    // ======================= USERS LIST =======================
    public void viewUsers() {
        String sql = "SELECT id, u_username, u_role, u_status FROM tble_user";
        try (ResultSet rs = fetchRecord(sql)) {
            System.out.println("\n--- Registered Users ---");
            boolean hasUsers = false;
            while (rs != null && rs.next()) {
                hasUsers = true;
                System.out.println("ID: " + rs.getInt("id") +
                        " | Username: " + rs.getString("u_username") +
                        " | Role: " + rs.getString("u_role") +
                        " | Status: " + rs.getString("u_status"));
            }
            if (!hasUsers) System.out.println("No users found.");
        } catch (SQLException e) {
            System.out.println("Error viewing users: " + e.getMessage());
        }
    }

    // ======================= CLEAR/RESET TABLE =======================
    public void clearTable(String tableName) {
        String sql = "DELETE FROM " + tableName;
        try (Connection conn = connectDB(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            int rows = pstmt.executeUpdate();
            System.out.println("Table '" + tableName + "' cleared (" + rows + " rows deleted).");
            // Reset auto-increment for SQLite
            try (Statement stmt = conn.createStatement()) {
                stmt.executeUpdate("DELETE FROM sqlite_sequence WHERE name='" + tableName + "'");
            }
        } catch (SQLException e) {
            System.out.println("Error clearing table: " + e.getMessage());
        }
    }
}

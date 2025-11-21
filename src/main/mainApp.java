package main;

import config.config;
import java.util.Scanner;

public class mainApp {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        config db = new config();
        db.createTables();

        int choice;
        do {
            System.out.println("\n===== CAR RENTAL SYSTEM =====");
            System.out.println("1. Register");
            System.out.println("2. Login");
            System.out.println("3. Exit");
            System.out.print("Enter choice: ");
            choice = sc.nextInt();
            sc.nextLine(); // consume newline

            switch (choice) {
                case 1:
                    System.out.print("Enter username: ");
                    String uname = sc.nextLine();
                    System.out.print("Enter password: ");
                    String upass = sc.nextLine();
                    System.out.print("Enter role (admin/customer): ");
                    String role = sc.nextLine().toLowerCase();
                    db.registerUser(uname, upass, role);
                    break;

                case 2:
                    System.out.print("Enter username: ");
                    String luser = sc.nextLine();
                    System.out.print("Enter password: ");
                    String lpass = sc.nextLine();
                    String loginResult = db.loginUser(luser, lpass);

                    if (loginResult != null) {
                        String[] parts = loginResult.split(":");
                        String roleLoggedIn = parts[0];
                        int userId = Integer.parseInt(parts[1]);
                        System.out.println("Login successful! Welcome " + luser + " (" + roleLoggedIn + ")");
                        if (roleLoggedIn.equals("admin")) {
                            adminMenu(db, sc);
                        } else {
                            customerMenu(db, sc, userId);
                        }
                    } else {
                        System.out.println("Invalid credentials or account not approved.");
                    }
                    break;

                case 3:
                    System.out.println("Exiting system...");
                    break;

                default:
                    System.out.println("Invalid Choice.");
            }
        } while (choice != 3);

        sc.close();
    }

    // ======================= ADMIN MENU =======================
    private static void adminMenu(config db, Scanner sc) {
        int opt;
        do {
            System.out.println("\n===== ADMIN DASHBOARD =====");
            System.out.println("1. Add Car");
            System.out.println("2. View Cars");
            System.out.println("3. View Users");
            System.out.println("4. Delete Car");
            System.out.println("5. View Rental History");
            System.out.println("6. Clear/Reset Table");
            System.out.println("7. Logout");
            System.out.print("Enter option: ");
            opt = sc.nextInt();
            sc.nextLine();

            switch (opt) {
                case 1:
                    System.out.print("Enter Car Name: ");
                    String cname = sc.nextLine();
                    System.out.print("Enter Plate Number: ");
                    String plate = sc.nextLine();
                    System.out.print("Enter Status (Available / Maintenance): ");
                    String status = sc.nextLine();
                    System.out.print("Enter Price per Day (Pesos): ");
                    double price = sc.nextDouble();
                    sc.nextLine();
                    db.addCar(cname, plate, status, price);
                    break;

                case 2:
                    db.viewCars();
                    break;

                case 3:
                    db.viewUsers();
                    break;

                case 4:
                    db.viewCars();
                    System.out.print("Enter Car ID to delete: ");
                    int delId = sc.nextInt();
                    sc.nextLine();
                    db.deleteCar(delId);
                    break;

                case 5:
                    db.viewRentalHistory();
                    break;

                case 6:
                    System.out.print("Enter table name to clear (tble_user, cars, tabl_rental): ");
                    String tableName = sc.nextLine();
                    db.clearTable(tableName);
                    break;

                case 7:
                    System.out.println("Logging out...");
                    break;

                default:
                    System.out.println("Invalid choice.");
            }
        } while (opt != 7);
    }

    // ======================= CUSTOMER MENU =======================
    private static void customerMenu(config db, Scanner sc, int customerId) {
        int opt;
        do {
            System.out.println("\n===== CUSTOMER DASHBOARD =====");
            System.out.println("1. View Cars");
            System.out.println("2. Rent Car");
            System.out.println("3. Return Car");
            System.out.println("4. View My Rentals");
            System.out.println("5. Logout");
            System.out.print("Enter option: ");
            opt = sc.nextInt();
            sc.nextLine(); // consume newline

            switch (opt) {
                case 1:
                    db.viewCars();
                    break;

                case 2:
                    db.viewCars();
                    System.out.print("Enter Car ID to rent: ");
                    int rentId = sc.nextInt();
                    sc.nextLine();
                    db.rentCar(rentId, customerId);
                    break;

                case 3:
                    // Show only rented cars for this customer
                    db.returnCar(customerId);
                    System.out.print("Enter Car ID to return: ");
                    int returnId = sc.nextInt();
                    sc.nextLine();
                    db.returnCar(returnId, customerId);
                    break;

                case 4:
                    db.viewRentals(customerId);
                    break;

                case 5:
                    System.out.println("Logging out...");
                    break;

                default:
                    System.out.println("Invalid choice.");
            }
        } while (opt != 5);
    }
}

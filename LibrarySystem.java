import java.sql.*;
import java.util.Scanner;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class LibrarySystem {

    static final String URL = "jdbc:mysql://localhost:3306/library?useSSL=false&serverTimezone=UTC";
    static final String USER = "root";
    static final String PASS = "shanmuja@2004";

    static Connection conn;
    static Scanner sc = new Scanner(System.in);
    static final double FINE_PER_DAY = 5.0;

    public static void main(String[] args) {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            conn = DriverManager.getConnection(URL, USER, PASS);

            System.out.println("Connected to Database ");

            boolean exit = false;

            while (!exit) {
                System.out.println("\n===== LIBRARY MENU =====");
                System.out.println("1. Add Book");
                System.out.println("2. Search Book");
                System.out.println("3. Issue Book");
                System.out.println("4. Return Book");
                System.out.println("5. Previous Records");
                System.out.println("6. Add Member");
                System.out.println("7. View Members");
                System.out.println("8. Issued Books Status");
                System.out.println("9. Exit");
                System.out.print("Enter choice: ");

                int choice = sc.nextInt();
                sc.nextLine();

                switch (choice) {
                    case 1: addBook(); break;
                    case 2: searchBook(); break;
                    case 3: issueBook(); break;
                    case 4: returnBook(); break;
                    case 5: viewPreviousRecords(); break;
                    case 6: addMember(); break;
                    case 7: viewMembers(); break;
                    case 8: viewIssuedBooks(); break;
                    case 9: exit = true; break;
                    default: System.out.println("Invalid Choice!");
                }
            }

            conn.close();
            System.out.println("Exited ");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ================= BOOK METHODS =================

    static void addBook() throws SQLException {
        System.out.print("Enter Title: ");
        String title = sc.nextLine();

        System.out.print("Enter Author: ");
        String author = sc.nextLine();

        System.out.print("Enter Category: ");
        String category = sc.nextLine();

        System.out.print("Enter Total Copies: ");
        int total = sc.nextInt();
        sc.nextLine();

        String sql = "INSERT INTO books (Title, Author, Category, TotalCopies, AvailableCopies) VALUES (?, ?, ?, ?, ?)";
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, title);
        ps.setString(2, author);
        ps.setString(3, category);
        ps.setInt(4, total);
        ps.setInt(5, total);
        ps.executeUpdate();

        System.out.println("Book added successfully ");
    }

    static void searchBook() throws SQLException {
        System.out.print("Enter Title/Author: ");
        String keyword = sc.nextLine();

        String sql = "SELECT * FROM books WHERE Title LIKE ? OR Author LIKE ?";
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, "%" + keyword + "%");
        ps.setString(2, "%" + keyword + "%");

        ResultSet rs = ps.executeQuery();
        boolean found = false;

        System.out.println("+--------+----------------------+----------------------+-----------+");
        System.out.println("| BookID | Title                | Author               | Available |");
        System.out.println("+--------+----------------------+----------------------+-----------+");

        while (rs.next()) {
            found = true;
            System.out.printf("| %-6d | %-20s | %-20s | %-9d |\n",
                    rs.getInt("BookID"),
                    rs.getString("Title"),
                    rs.getString("Author"),
                    rs.getInt("AvailableCopies"));
        }

        System.out.println("+--------+----------------------+----------------------+-----------+");

        if (!found) System.out.println("Book not found");
    }

    // ================= MEMBER METHODS =================

    static void addMember() throws SQLException {
        System.out.print("Enter Name: ");
        String name = sc.nextLine();

        System.out.print("Enter Department: ");
        String dept = sc.nextLine();

        String sql = "INSERT INTO members (Name, Department) VALUES (?, ?)";
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setString(1, name);
        ps.setString(2, dept);
        ps.executeUpdate();

        System.out.println("Member added successfully ");
    }

    static void viewMembers() throws SQLException {
        String sql = "SELECT * FROM members";
        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery(sql);

        System.out.println("\nMEMBERS LIST");

        System.out.println("+----------+----------------------+----------------------+");
        System.out.println("| MemberID | Name                 | Department           |");
        System.out.println("+----------+----------------------+----------------------+");

        while (rs.next()) {
            System.out.printf("| %-8d | %-20s | %-20s |\n",
                    rs.getInt("MemberID"),
                    rs.getString("Name"),
                    rs.getString("Department"));
        }

        System.out.println("+----------+----------------------+----------------------+");
    }

    // ================= ISSUE / RETURN =================

    static void issueBook() throws SQLException {
        System.out.print("Enter Member ID: ");
        int memberId = sc.nextInt();

        System.out.print("Enter Book ID: ");
        int bookId = sc.nextInt();
        sc.nextLine();

        // Check member
        PreparedStatement ps1 = conn.prepareStatement("SELECT * FROM members WHERE MemberID=?");
        ps1.setInt(1, memberId);
        ResultSet rs1 = ps1.executeQuery();

        if (!rs1.next()) {
            System.out.println("Member not found");
            return;
        }

        // Prevent duplicate issue
        PreparedStatement check = conn.prepareStatement(
                "SELECT * FROM transactions WHERE MemberID=? AND BookID=? AND Status='ISSUED'");
        check.setInt(1, memberId);
        check.setInt(2, bookId);
        ResultSet rsCheck = check.executeQuery();

        if (rsCheck.next()) {
            System.out.println("This book is already issued to this member!");
            return;
        }

        // Check availability
        PreparedStatement ps2 = conn.prepareStatement("SELECT AvailableCopies FROM books WHERE BookID=?");
        ps2.setInt(1, bookId);
        ResultSet rs2 = ps2.executeQuery();

        if (rs2.next() && rs2.getInt("AvailableCopies") > 0) {

            PreparedStatement ps3 = conn.prepareStatement(
                    "INSERT INTO transactions (BookID, MemberID, IssueDate, Status, Fine) VALUES (?, ?, ?, ?, ?)");
            ps3.setInt(1, bookId);
            ps3.setInt(2, memberId);
            ps3.setDate(3, Date.valueOf(LocalDate.now()));
            ps3.setString(4, "ISSUED");
            ps3.setDouble(5, 0);
            ps3.executeUpdate();

            PreparedStatement ps4 = conn.prepareStatement(
                    "UPDATE books SET AvailableCopies = AvailableCopies - 1 WHERE BookID=?");
            ps4.setInt(1, bookId);
            ps4.executeUpdate();

            System.out.println("Book issued successfully");

        } else {
            System.out.println("Book not available");
        }
    }

    static void returnBook() throws SQLException {
        System.out.print("Enter Member ID: ");
        int memberId = sc.nextInt();

        System.out.print("Enter Book ID: ");
        int bookId = sc.nextInt();
        sc.nextLine();

        PreparedStatement ps1 = conn.prepareStatement(
                "SELECT * FROM transactions WHERE MemberID=? AND BookID=? AND Status='ISSUED'");
        ps1.setInt(1, memberId);
        ps1.setInt(2, bookId);

        ResultSet rs1 = ps1.executeQuery();

        if (rs1.next()) {
            Date issueDate = rs1.getDate("IssueDate");
            LocalDate dueDate = issueDate.toLocalDate().plusDays(14);
            LocalDate today = LocalDate.now();

            long delay = ChronoUnit.DAYS.between(dueDate, today);
            double fine = (delay > 0) ? delay * FINE_PER_DAY : 0;

            PreparedStatement ps2 = conn.prepareStatement(
                    "UPDATE transactions SET ReturnDate=?, Status='RETURNED', Fine=? WHERE TransactionID=?");
            ps2.setDate(1, Date.valueOf(today));
            ps2.setDouble(2, fine);
            ps2.setInt(3, rs1.getInt("TransactionID"));
            ps2.executeUpdate();

            PreparedStatement ps3 = conn.prepareStatement(
                    "UPDATE books SET AvailableCopies = AvailableCopies + 1 WHERE BookID=?");
            ps3.setInt(1, bookId);
            ps3.executeUpdate();

            System.out.println("Book returned Fine: " + fine);

        } else {
            System.out.println("No record found");
        }
    }

    // ================= REPORTS =================

    static void viewIssuedBooks() throws SQLException {
        String sql = "SELECT m.MemberID, m.Name, b.Title, t.IssueDate " +
                     "FROM transactions t " +
                     "JOIN members m ON t.MemberID = m.MemberID " +
                     "JOIN books b ON t.BookID = b.BookID " +
                     "WHERE t.Status='ISSUED'";

        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery(sql);

        System.out.println("\nCURRENT ISSUED BOOKS");

        System.out.println("+----------+----------------------+----------------------+------------+");
        System.out.println("| MemberID | Name                 | Book Title           | IssueDate  |");
        System.out.println("+----------+----------------------+----------------------+------------+");

        while (rs.next()) {
            System.out.printf("| %-8d | %-20s | %-20s | %-10s |\n",
                    rs.getInt("MemberID"),
                    rs.getString("Name"),
                    rs.getString("Title"),
                    rs.getDate("IssueDate"));
        }

        System.out.println("+----------+----------------------+----------------------+------------+");
    }

    static void viewPreviousRecords() throws SQLException {
        String sql = "SELECT t.TransactionID, t.BookID, b.Title, t.MemberID, t.IssueDate, t.ReturnDate, t.Status, t.Fine " +
                     "FROM transactions t " +
                     "JOIN books b ON t.BookID=b.BookID " +
                     "WHERE t.Status='RETURNED'";

        Statement st = conn.createStatement();
        ResultSet rs = st.executeQuery(sql);

        System.out.println("\nPREVIOUS RECORDS");

        System.out.println("+----------+--------+----------------------+----------+------------+------------+------------+--------+");
        System.out.println("| TransID  | BookID | Title                | MemberID | IssueDate  | ReturnDate | Status     | Fine   |");
        System.out.println("+----------+--------+----------------------+----------+------------+------------+------------+--------+");

        while (rs.next()) {
            System.out.printf("| %-8d | %-6d | %-20s | %-8d | %-10s | %-10s | %-10s | %-6.2f |\n",
                    rs.getInt("TransactionID"),
                    rs.getInt("BookID"),
                    rs.getString("Title"),
                    rs.getInt("MemberID"),
                    rs.getDate("IssueDate"),
                    rs.getDate("ReturnDate"),
                    rs.getString("Status"),
                    rs.getDouble("Fine"));
        }

        System.out.println("+----------+--------+----------------------+----------+------------+------------+------------+--------+");
    }
}
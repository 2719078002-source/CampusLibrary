package campus.library;

import campus.library.Models.*;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class LibraryRepository {
    private final Database database;

    public record DashboardStats(int titles, int availableCopies, int activeLoans,
                                 int overdueLoans, int reservations) {}

    public LibraryRepository(Database database) { this.database = database; }

    public void initialise() throws SQLException {
        String[] schema = {
            "CREATE TABLE IF NOT EXISTS users (" +
                "id BIGINT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(50) NOT NULL UNIQUE," +
                "password_hash VARCHAR(255) NOT NULL, full_name VARCHAR(100) NOT NULL," +
                "email VARCHAR(120) NOT NULL, role VARCHAR(10) NOT NULL) ENGINE=InnoDB",
            "CREATE TABLE IF NOT EXISTS books (" +
                "id BIGINT AUTO_INCREMENT PRIMARY KEY, isbn VARCHAR(20) NOT NULL UNIQUE," +
                "title VARCHAR(180) NOT NULL, author VARCHAR(140) NOT NULL, category VARCHAR(60) NOT NULL," +
                "publisher VARCHAR(120) NOT NULL, publication_year INT NOT NULL, location VARCHAR(40) NOT NULL," +
                "total_copies INT NOT NULL CHECK(total_copies >= 0)," +
                "available_copies INT NOT NULL CHECK(available_copies >= 0), created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP) ENGINE=InnoDB",
            "CREATE TABLE IF NOT EXISTS loans (" +
                "id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL, book_id BIGINT NOT NULL," +
                "borrowed_at DATE NOT NULL, due_at DATE NOT NULL, returned_at DATE NULL," +
                "status VARCHAR(12) NOT NULL, CONSTRAINT fk_loans_user FOREIGN KEY(user_id) REFERENCES users(id)," +
                "CONSTRAINT fk_loans_book FOREIGN KEY(book_id) REFERENCES books(id)," +
                "INDEX idx_loans_status(status), INDEX idx_loans_user(user_id)) ENGINE=InnoDB",
            "CREATE TABLE IF NOT EXISTS reservations (" +
                "id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL, book_id BIGINT NOT NULL," +
                "reserved_at DATE NOT NULL, status VARCHAR(12) NOT NULL," +
                "CONSTRAINT fk_res_user FOREIGN KEY(user_id) REFERENCES users(id)," +
                "CONSTRAINT fk_res_book FOREIGN KEY(book_id) REFERENCES books(id)," +
                "INDEX idx_res_user(user_id), INDEX idx_res_status(status)) ENGINE=InnoDB",
            "CREATE TABLE IF NOT EXISTS activity_log (" +
                "id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NULL, action VARCHAR(60) NOT NULL," +
                "details VARCHAR(300) NOT NULL, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "CONSTRAINT fk_log_user FOREIGN KEY(user_id) REFERENCES users(id)) ENGINE=InnoDB"
        };
        try (Connection c = database.getConnection(); Statement s = c.createStatement()) {
            for (String sql : schema) s.execute(sql);
            try (ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM users")) {
                rs.next();
                if (rs.getInt(1) == 0) seed(c);
            }
        }
    }

    private void seed(Connection c) throws SQLException {
        insertUser(c, "student", "Library123!", "Xuanming Zhang", "stu0253027@cgt.bitzh.edu.cn", "STUDENT");
        insertUser(c, "admin", "Admin123!", "Na Han", "na.han@cgt.bitzh.edu.cn", "ADMIN");
        Object[][] books = {
            {"9780132350884", "Clean Code", "Robert C. Martin", "Software Engineering", "Prentice Hall", 2008, "A-03-12", 4, 3},
            {"9780201633610", "Design Patterns", "Erich Gamma et al.", "Software Engineering", "Addison-Wesley", 1994, "A-03-14", 3, 2},
            {"9780078022159", "Database System Concepts", "Abraham Silberschatz", "Databases", "McGraw-Hill", 2019, "B-01-06", 3, 3},
            {"9780132126953", "Computer Networking: A Top-Down Approach", "James Kurose", "Networks", "Pearson", 2021, "B-04-02", 2, 0},
            {"9780262033848", "Introduction to Algorithms", "Thomas H. Cormen", "Algorithms", "MIT Press", 2009, "C-02-09", 4, 3},
            {"9780133943030", "Software Engineering", "Ian Sommerville", "Software Engineering", "Pearson", 2015, "A-03-02", 5, 5},
            {"9780135957059", "The Pragmatic Programmer", "David Thomas", "Software Engineering", "Addison-Wesley", 2019, "A-02-11", 2, 2},
            {"9781119800361", "Operating System Concepts", "Abraham Silberschatz", "Operating Systems", "Wiley", 2020, "C-01-04", 3, 3},
            {"9780134610993", "Artificial Intelligence: A Modern Approach", "Stuart Russell", "Artificial Intelligence", "Pearson", 2021, "D-03-08", 2, 2},
            {"9781491910771", "Head First Java", "Kathy Sierra", "Programming", "O'Reilly", 2022, "A-01-01", 4, 4},
            {"9780134685991", "Effective Java", "Joshua Bloch", "Programming", "Addison-Wesley", 2018, "A-01-08", 3, 3},
            {"9781491950357", "Learning SQL", "Alan Beaulieu", "Databases", "O'Reilly", 2020, "B-01-11", 2, 2}
        };
        String sql = "INSERT INTO books(isbn,title,author,category,publisher,publication_year,location,total_copies,available_copies) VALUES(?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (Object[] b : books) {
                for (int i = 0; i < b.length; i++) ps.setObject(i + 1, b[i]);
                ps.executeUpdate();
            }
        }
        LocalDate today = LocalDate.now();
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO loans(user_id,book_id,borrowed_at,due_at,returned_at,status) VALUES(1,5,?,?,NULL,'ACTIVE')")) {
            ps.setDate(1, Date.valueOf(today.minusDays(10)));
            ps.setDate(2, Date.valueOf(today.plusDays(4)));
            ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO loans(user_id,book_id,borrowed_at,due_at,returned_at,status) VALUES(1,2,?,?,?,'RETURNED')")) {
            ps.setDate(1, Date.valueOf(today.minusDays(40)));
            ps.setDate(2, Date.valueOf(today.minusDays(26)));
            ps.setDate(3, Date.valueOf(today.minusDays(28)));
            ps.executeUpdate();
        }
        log(1L, "SYSTEM_INITIALISED", "Initial catalogue and demonstration accounts created");
    }

    private void insertUser(Connection c, String username, String password, String name, String email, String role) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO users(username,password_hash,full_name,email,role) VALUES(?,?,?,?,?)")) {
            ps.setString(1, username);
            ps.setString(2, Passwords.hash(password.toCharArray()));
            ps.setString(3, name);
            ps.setString(4, email);
            ps.setString(5, role);
            ps.executeUpdate();
        }
    }

    private User mapUser(ResultSet rs) throws SQLException {
        return new User(rs.getLong("id"), rs.getString("username"), rs.getString("full_name"), rs.getString("email"), rs.getString("role"));
    }

    public Optional<User> authenticate(String username, char[] password) {
        String sql = "SELECT * FROM users WHERE username=?";
        try (Connection c = database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && Passwords.verify(password, rs.getString("password_hash"))) return Optional.of(mapUser(rs));
            }
            return Optional.empty();
        } catch (SQLException ex) { throw new DataAccessException(ex); }
    }

    public Optional<User> findUser(long id) {
        try (Connection c = database.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT * FROM users WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? Optional.of(mapUser(rs)) : Optional.empty(); }
        } catch (SQLException ex) { throw new DataAccessException(ex); }
    }

    public DashboardStats stats(Long userId) {
        String scope = userId == null ? "" : " AND user_id=" + userId;
        try (Connection c = database.getConnection(); Statement s = c.createStatement()) {
            int titles = scalar(s, "SELECT COUNT(*) FROM books");
            int copies = scalar(s, "SELECT COALESCE(SUM(available_copies),0) FROM books");
            int active = scalar(s, "SELECT COUNT(*) FROM loans WHERE status='ACTIVE'" + scope);
            int overdue = scalar(s, "SELECT COUNT(*) FROM loans WHERE status='ACTIVE' AND due_at<CURDATE()" + scope);
            int reservations = scalar(s, "SELECT COUNT(*) FROM reservations WHERE status='WAITING'" + scope);
            return new DashboardStats(titles, copies, active, overdue, reservations);
        } catch (SQLException ex) { throw new DataAccessException(ex); }
    }

    private int scalar(Statement s, String sql) throws SQLException {
        try (ResultSet rs = s.executeQuery(sql)) { rs.next(); return rs.getInt(1); }
    }

    public List<Book> listBooks(String query, String category, String availability) {
        StringBuilder sql = new StringBuilder("SELECT * FROM books WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (query != null && !query.isBlank()) {
            sql.append(" AND (title LIKE ? OR author LIKE ? OR isbn LIKE ?)");
            String q = "%" + query.trim() + "%";
            params.add(q); params.add(q); params.add(q);
        }
        if (category != null && !category.isBlank()) { sql.append(" AND category=?"); params.add(category); }
        if ("available".equals(availability)) sql.append(" AND available_copies>0");
        if ("unavailable".equals(availability)) sql.append(" AND available_copies=0");
        sql.append(" ORDER BY category,title");
        try (Connection c = database.getConnection(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<Book> books = new ArrayList<>();
                while (rs.next()) books.add(mapBook(rs));
                return books;
            }
        } catch (SQLException ex) { throw new DataAccessException(ex); }
    }

    public List<String> categories() {
        try (Connection c = database.getConnection(); Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT DISTINCT category FROM books ORDER BY category")) {
            List<String> result = new ArrayList<>();
            while (rs.next()) result.add(rs.getString(1));
            return result;
        } catch (SQLException ex) { throw new DataAccessException(ex); }
    }

    public Optional<Book> findBook(long id) {
        try (Connection c = database.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT * FROM books WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? Optional.of(mapBook(rs)) : Optional.empty(); }
        } catch (SQLException ex) { throw new DataAccessException(ex); }
    }

    private Book mapBook(ResultSet rs) throws SQLException {
        return new Book(rs.getLong("id"), rs.getString("isbn"), rs.getString("title"), rs.getString("author"),
            rs.getString("category"), rs.getString("publisher"), rs.getInt("publication_year"), rs.getString("location"),
            rs.getInt("total_copies"), rs.getInt("available_copies"));
    }

    private void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
    }

    public List<Loan> listLoans(Long userId, String status) {
        StringBuilder sql = new StringBuilder("SELECT l.*,u.username,u.full_name,b.title,b.isbn FROM loans l " +
            "JOIN users u ON u.id=l.user_id JOIN books b ON b.id=l.book_id WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (userId != null) { sql.append(" AND l.user_id=?"); params.add(userId); }
        if (status != null && !status.isBlank()) {
            if ("overdue".equals(status)) sql.append(" AND l.status='ACTIVE' AND l.due_at<CURDATE()");
            else { sql.append(" AND l.status=?"); params.add(status.toUpperCase()); }
        }
        sql.append(" ORDER BY l.status='ACTIVE' DESC,l.due_at,l.id DESC");
        try (Connection c = database.getConnection(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<Loan> loans = new ArrayList<>();
                while (rs.next()) loans.add(new Loan(rs.getLong("id"), rs.getLong("user_id"), rs.getLong("book_id"),
                    rs.getString("username"), rs.getString("full_name"), rs.getString("title"), rs.getString("isbn"),
                    rs.getDate("borrowed_at").toLocalDate(), rs.getDate("due_at").toLocalDate(),
                    rs.getDate("returned_at") == null ? null : rs.getDate("returned_at").toLocalDate(), rs.getString("status")));
                return loans;
            }
        } catch (SQLException ex) { throw new DataAccessException(ex); }
    }

    public List<Reservation> listReservations(long userId) {
        String sql = "SELECT r.*,b.title,b.isbn FROM reservations r JOIN books b ON b.id=r.book_id WHERE r.user_id=? ORDER BY r.status,r.reserved_at DESC";
        try (Connection c = database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Reservation> result = new ArrayList<>();
                while (rs.next()) result.add(new Reservation(rs.getLong("id"), rs.getLong("user_id"), rs.getLong("book_id"),
                    rs.getString("title"), rs.getString("isbn"), rs.getDate("reserved_at").toLocalDate(), rs.getString("status")));
                return result;
            }
        } catch (SQLException ex) { throw new DataAccessException(ex); }
    }

    public List<Activity> listActivity() {
        String sql = "SELECT a.*,COALESCE(u.username,'System') username FROM activity_log a LEFT JOIN users u ON u.id=a.user_id ORDER BY a.id DESC LIMIT 100";
        try (Connection c = database.getConnection(); Statement s = c.createStatement(); ResultSet rs = s.executeQuery(sql)) {
            List<Activity> result = new ArrayList<>();
            while (rs.next()) result.add(new Activity(rs.getLong("id"), rs.getString("username"), rs.getString("action"),
                rs.getString("details"), rs.getTimestamp("created_at").toString()));
            return result;
        } catch (SQLException ex) { throw new DataAccessException(ex); }
    }

    public String borrowBook(long userId, long bookId) {
        return inTransaction(c -> {
            Book book = lockBook(c, bookId);
            if (book.availableCopies() <= 0) throw new BusinessException("No copy is currently available. A reservation can be placed instead.");
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM loans WHERE user_id=? AND book_id=? AND status='ACTIVE'")) {
                ps.setLong(1, userId); ps.setLong(2, bookId);
                try (ResultSet rs = ps.executeQuery()) { rs.next(); if (rs.getInt(1) > 0) throw new BusinessException("This title is already in the active loan list."); }
            }
            LocalDate today = LocalDate.now();
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO loans(user_id,book_id,borrowed_at,due_at,status) VALUES(?,?,?,?,'ACTIVE')")) {
                ps.setLong(1, userId); ps.setLong(2, bookId); ps.setDate(3, Date.valueOf(today)); ps.setDate(4, Date.valueOf(today.plusDays(14)));
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE books SET available_copies=available_copies-1 WHERE id=? AND available_copies>0")) {
                ps.setLong(1, bookId);
                if (ps.executeUpdate() != 1) throw new BusinessException("The copy was borrowed by another user. Please retry.");
            }
            log(c, userId, "BOOK_BORROWED", book.title() + " due " + today.plusDays(14));
            return "Borrowed successfully. The due date is " + today.plusDays(14) + ".";
        });
    }

    public String returnBook(long userId, long loanId, boolean admin) {
        return inTransaction(c -> {
            String sql = "SELECT l.*,b.title FROM loans l JOIN books b ON b.id=l.book_id WHERE l.id=? FOR UPDATE";
            long bookId;
            String title;
            String status;
            long owner;
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setLong(1, loanId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new BusinessException("The loan record could not be found.");
                    bookId = rs.getLong("book_id"); title = rs.getString("title"); status = rs.getString("status"); owner = rs.getLong("user_id");
                }
            }
            if (!admin && owner != userId) throw new BusinessException("Only the borrower can return this loan.");
            if (!"ACTIVE".equals(status)) throw new BusinessException("This loan has already been returned.");
            try (PreparedStatement ps = c.prepareStatement("UPDATE loans SET status='RETURNED',returned_at=CURDATE() WHERE id=?")) {
                ps.setLong(1, loanId); ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE books SET available_copies=LEAST(total_copies,available_copies+1) WHERE id=?")) {
                ps.setLong(1, bookId); ps.executeUpdate();
            }
            log(c, userId, "BOOK_RETURNED", title + " · loan #" + loanId);
            return "Return recorded successfully. The copy is available again.";
        });
    }

    public String reserveBook(long userId, long bookId) {
        return inTransaction(c -> {
            Book book = lockBook(c, bookId);
            if (book.availableCopies() > 0) throw new BusinessException("A copy is available now. Please use Borrow instead of Reserve.");
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM reservations WHERE user_id=? AND book_id=? AND status='WAITING'")) {
                ps.setLong(1, userId); ps.setLong(2, bookId);
                try (ResultSet rs = ps.executeQuery()) { rs.next(); if (rs.getInt(1) > 0) throw new BusinessException("A waiting reservation already exists for this title."); }
            }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO reservations(user_id,book_id,reserved_at,status) VALUES(?,?,CURDATE(),'WAITING')")) {
                ps.setLong(1, userId); ps.setLong(2, bookId); ps.executeUpdate();
            }
            log(c, userId, "BOOK_RESERVED", book.title());
            return "Reservation added. It now appears in the reservation list.";
        });
    }

    public String cancelReservation(long userId, long reservationId) {
        return inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE reservations SET status='CANCELLED' WHERE id=? AND user_id=? AND status='WAITING'")) {
                ps.setLong(1, reservationId); ps.setLong(2, userId);
                if (ps.executeUpdate() != 1) throw new BusinessException("The waiting reservation could not be found.");
            }
            log(c, userId, "RESERVATION_CANCELLED", "Reservation #" + reservationId);
            return "Reservation cancelled.";
        });
    }

    public String addBook(long userId, String isbn, String title, String author, String category,
                          String publisher, int year, String location, int copies) {
        return inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO books(isbn,title,author,category,publisher,publication_year,location,total_copies,available_copies) VALUES(?,?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, isbn); ps.setString(2, title); ps.setString(3, author); ps.setString(4, category);
                ps.setString(5, publisher); ps.setInt(6, year); ps.setString(7, location); ps.setInt(8, copies); ps.setInt(9, copies);
                ps.executeUpdate();
            } catch (SQLIntegrityConstraintViolationException ex) {
                throw new BusinessException("A book with this ISBN already exists.");
            }
            log(c, userId, "BOOK_ADDED", title + " · " + copies + " copies");
            return "New catalogue record added.";
        });
    }

    public String updateBook(long userId, long bookId, String title, String author, String category,
                             String publisher, int year, String location, int totalCopies) {
        return inTransaction(c -> {
            Book old = lockBook(c, bookId);
            int onLoan = old.totalCopies() - old.availableCopies();
            if (totalCopies < onLoan) throw new BusinessException("Total copies cannot be lower than the " + onLoan + " copies currently on loan.");
            int available = totalCopies - onLoan;
            try (PreparedStatement ps = c.prepareStatement("UPDATE books SET title=?,author=?,category=?,publisher=?,publication_year=?,location=?,total_copies=?,available_copies=? WHERE id=?")) {
                ps.setString(1, title); ps.setString(2, author); ps.setString(3, category); ps.setString(4, publisher);
                ps.setInt(5, year); ps.setString(6, location); ps.setInt(7, totalCopies); ps.setInt(8, available); ps.setLong(9, bookId);
                ps.executeUpdate();
            }
            log(c, userId, "BOOK_UPDATED", title + " · total " + totalCopies);
            return "Catalogue record updated. Availability remains consistent with active loans.";
        });
    }

    public Map<String, Integer> categoryCounts() {
        Map<String, Integer> result = new LinkedHashMap<>();
        try (Connection c = database.getConnection(); Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT category,COUNT(*) FROM books GROUP BY category ORDER BY category")) {
            while (rs.next()) result.put(rs.getString(1), rs.getInt(2));
            return result;
        } catch (SQLException ex) { throw new DataAccessException(ex); }
    }

    private Book lockBook(Connection c, long bookId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM books WHERE id=? FOR UPDATE")) {
            ps.setLong(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new BusinessException("The catalogue record could not be found.");
                return mapBook(rs);
            }
        }
    }

    private interface TransactionWork<T> { T run(Connection c) throws Exception; }

    private <T> T inTransaction(TransactionWork<T> work) {
        try (Connection c = database.getConnection()) {
            c.setAutoCommit(false);
            try {
                T result = work.run(c);
                c.commit();
                return result;
            } catch (Exception ex) {
                c.rollback();
                if (ex instanceof BusinessException business) throw business;
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new DataAccessException(ex);
        }
    }

    public void log(Long userId, String action, String details) {
        try (Connection c = database.getConnection()) { log(c, userId, action, details); }
        catch (SQLException ex) { throw new DataAccessException(ex); }
    }

    private void log(Connection c, Long userId, String action, String details) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO activity_log(user_id,action,details) VALUES(?,?,?)")) {
            if (userId == null) ps.setNull(1, Types.BIGINT); else ps.setLong(1, userId);
            ps.setString(2, action); ps.setString(3, details.length() > 300 ? details.substring(0, 300) : details);
            ps.executeUpdate();
        }
    }

    public static class BusinessException extends RuntimeException {
        public BusinessException(String message) { super(message); }
    }

    public static final class DataAccessException extends RuntimeException {
        public DataAccessException(Throwable cause) { super(cause); }
    }
}

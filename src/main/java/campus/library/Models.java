package campus.library;

import java.time.LocalDate;

public final class Models {
    private Models() {}

    public record User(long id, String username, String fullName, String email, String role) {
        public boolean isAdmin() { return "ADMIN".equals(role); }
    }

    public record Book(long id, String isbn, String title, String author, String category,
                       String publisher, int publicationYear, String location,
                       int totalCopies, int availableCopies) {
        public String availability() {
            return availableCopies > 0 ? "AVAILABLE" : "ON LOAN";
        }
    }

    public record Loan(long id, long userId, long bookId, String username, String borrower,
                       String title, String isbn, LocalDate borrowedAt, LocalDate dueAt,
                       LocalDate returnedAt, String status) {
        public boolean isOverdue() {
            return "ACTIVE".equals(status) && dueAt.isBefore(LocalDate.now());
        }
        public String displayStatus() {
            if ("RETURNED".equals(status)) return "RETURNED";
            return isOverdue() ? "OVERDUE" : "ACTIVE";
        }
    }

    public record Reservation(long id, long userId, long bookId, String title,
                              String isbn, LocalDate reservedAt, String status) {}

    public record Activity(long id, String username, String action, String details,
                           String createdAt) {}
}

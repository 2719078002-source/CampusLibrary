package campus.library;

import campus.library.Models.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class Views {
    private Views() {}

    public static String esc(Object value) {
        if (value == null) return "";
        return value.toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static String url(String value) { return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8); }
    private static String hidden(String csrf) { return "<input type='hidden' name='csrf' value='" + esc(csrf) + "'>"; }

    private static String head(String title) {
        return "<!doctype html><html lang='en'><head><meta charset='utf-8'>" +
            "<meta name='viewport' content='width=device-width,initial-scale=1'>" +
            "<meta name='theme-color' content='#f2e297'><meta name='description' content='Campus Library catalogue, borrowing and returns.'>" +
            "<title>" + esc(title) + " · Campus Library</title><link rel='icon' href='/favicon.svg' type='image/svg+xml'>" +
            "<link rel='manifest' href='/manifest.webmanifest'><link rel='stylesheet' href='/assets/app.css'></head>";
    }

    private static String layout(User user, String title, String active, String body, String message, String error,
                                 String csrf, LibraryRepository repository) {
        StringBuilder html = new StringBuilder(head(title));
        html.append("<body><a class='skip-link' href='#main'>Skip to content</a>");
        html.append("<header class='site-header'><a class='brand' href='/dashboard'><span class='brand-mark'>CL</span><span><b>CAMPUS LIBRARY</b><small>BORROWING DESK · HP2R48</small></span></a>");
        html.append("<nav class='main-nav' aria-label='Main navigation'>");
        html.append(navLink("/dashboard", "Overview", active, "dashboard"));
        html.append(navLink("/catalog", "Catalogue", active, "catalog"));
        html.append(navLink("/loans", user.isAdmin() ? "All loans" : "My loans", active, "loans"));
        if (user.isAdmin()) {
            html.append(navLink("/admin/books", "Manage books", active, "books"));
            html.append(navLink("/admin/activity", "Activity", active, "activity"));
        } else html.append(navLink("/reservations", "Reservations", active, "reservations"));
        html.append("</nav><div class='header-actions'><button class='text-button index-trigger' type='button' data-index-open>Index +</button>");
        html.append("<details class='account-menu'><summary><span class='status-dot'></span>").append(esc(user.fullName())).append("</summary>");
        html.append("<div class='account-popover'><small>SIGNED IN AS</small><b>").append(esc(user.username())).append("</b><span>").append(user.isAdmin() ? "Administrator" : "Student").append("</span>");
        html.append("<form method='post' action='/logout'>").append(hidden(csrf)).append("<button class='text-button' type='submit'>Sign out →</button></form></div></details></div></header>");
        html.append("<div class='utility-bar'><span>DIGITAL COLLECTION · 14-DAY LOAN PERIOD</span><span>").append(LocalDate.now()).append(" · ").append(user.isAdmin() ? "STAFF WORKSPACE" : "STUDENT WORKSPACE").append("</span></div>");
        if (message != null) html.append("<div class='flash success' role='status'><span>CONFIRMED</span>").append(esc(message)).append("<button type='button' data-dismiss aria-label='Dismiss'>×</button></div>");
        if (error != null) html.append("<div class='flash error' role='alert'><span>ATTENTION</span>").append(esc(error)).append("<button type='button' data-dismiss aria-label='Dismiss'>×</button></div>");
        html.append("<main id='main'>").append(body).append("</main>");
        html.append("<aside class='index-panel' aria-label='Library index' aria-hidden='true'><div class='index-panel-head'><span>LIBRARY INDEX</span><button class='text-button' type='button' data-index-close>Close ×</button></div><h2>Browse by<br>discipline.</h2><p>Direct access to the catalogue's subject classifications.</p><ol>");
        int index = 1;
        for (Map.Entry<String, Integer> entry : repository.categoryCounts().entrySet()) {
            html.append("<li><a href='/catalog?category=").append(url(entry.getKey())).append("'><span>").append(String.format("%02d", index++)).append("</span><b>").append(esc(entry.getKey())).append("</b><small>").append(entry.getValue()).append(" titles</small></a></li>");
        }
        html.append("</ol><a class='button dark' href='/catalog'>View complete catalogue →</a></aside><div class='index-scrim' data-index-close></div>");
        html.append("<footer><span>CAMPUS LIBRARY / CATALOGUE & CIRCULATION</span><span>Academic project · 2026</span></footer>");
        html.append("<script src='/assets/app.js'></script></body></html>");
        return html.toString();
    }

    private static String navLink(String href, String label, String active, String key) {
        return "<a href='" + href + "'" + (active.equals(key) ? " class='active' aria-current='page'" : "") + ">" + label + "</a>";
    }

    public static String login(String csrf, String error, String username) {
        StringBuilder html = new StringBuilder(head("Sign in"));
        html.append("<body class='login-page'><main class='login-shell'><section class='login-intro'><a class='brand' href='/login'><span class='brand-mark'>CL</span><span><b>CAMPUS LIBRARY</b><small>BORROWING DESK · HP2R48</small></span></a>");
        html.append("<div class='login-statement'><span class='eyebrow'>YOUR ACADEMIC READING, INDEXED</span><h1>Find the book.<br>Borrow with<br><em>confidence.</em></h1><p>A single point of access for catalogue discovery, borrowing, returns and reservations.</p></div>");
        html.append("<div class='login-meta'><span>01 / SEARCH</span><span>02 / BORROW</span><span>03 / RETURN</span></div></section>");
        html.append("<section class='login-form-wrap'><div class='login-form-head'><span>SECURE ACCESS</span><span>EST. 2026</span></div><div><h2>Welcome back.</h2><p>Enter your library account details to continue.</p>");
        if (error != null) html.append("<div class='inline-error' role='alert'><b>ACCESS DENIED</b>").append(esc(error)).append("</div>");
        html.append("<form class='login-form' method='post' action='/login'>").append(hidden(csrf));
        html.append("<label for='username'>Username</label><input id='username' name='username' autocomplete='username' required maxlength='50' value='").append(esc(username)).append("' placeholder='e.g. student'>");
        html.append("<label for='password'>Password</label><input id='password' name='password' type='password' autocomplete='current-password' required maxlength='100' placeholder='Enter your password'>");
        html.append("<button class='button dark login-submit' type='submit'>Sign in to the library <span>→</span></button></form></div>");
        html.append("<div class='demo-accounts'><h3>DEMONSTRATION ACCESS</h3><dl><div><dt>Student</dt><dd><code>student</code> / <code>Library123!</code></dd></div><div><dt>Administrator</dt><dd><code>admin</code> / <code>Admin123!</code></dd></div></dl><p>Role determines the available workspace and actions.</p></div></section></main>");
        html.append("<script src='/assets/app.js'></script></body></html>");
        return html.toString();
    }

    public static String dashboard(User user, LibraryRepository repository, String message, String error, String csrf) {
        LibraryRepository.DashboardStats stats = repository.stats(user.isAdmin() ? null : user.id());
        List<Loan> loans = repository.listLoans(user.isAdmin() ? null : user.id(), "ACTIVE");
        StringBuilder body = new StringBuilder();
        body.append("<section class='page-heading dashboard-heading'><div><span class='eyebrow'>CIRCULATION OVERVIEW / ").append(LocalDate.now()).append("</span><h1>").append(user.isAdmin() ? "The library,<br>at a glance." : "Good to see you,<br>").append(user.isAdmin() ? "" : esc(user.fullName().split(" ")[0]) + ".").append("</h1></div><p>").append(user.isAdmin() ? "Monitor collection availability, active circulation and administrative activity from one workspace." : "Your current reading and due dates are collected here. Search the catalogue to begin a new loan.").append("</p></section>");
        body.append("<section class='metrics' aria-label='Library statistics'>");
        body.append(metric(user.isAdmin() ? "Catalogue titles" : "Active loans", user.isAdmin() ? stats.titles() : stats.activeLoans(), "01"));
        body.append(metric(user.isAdmin() ? "Available copies" : "Overdue loans", user.isAdmin() ? stats.availableCopies() : stats.overdueLoans(), "02"));
        body.append(metric(user.isAdmin() ? "Active loans" : "Waiting reservations", user.isAdmin() ? stats.activeLoans() : stats.reservations(), "03"));
        body.append(metric(user.isAdmin() ? "Overdue loans" : "Loan period", user.isAdmin() ? stats.overdueLoans() : 14, "04", user.isAdmin() ? "" : "days"));
        body.append("</section>");
        body.append("<section class='dashboard-grid'><div class='dashboard-main'><div class='section-label'><span>") .append(user.isAdmin() ? "LIVE CIRCULATION" : "CURRENT READING").append("</span><a href='/loans'>View all →</a></div>");
        if (loans.isEmpty()) body.append(emptyState("No active loans", "The catalogue contains titles ready to borrow.", "/catalog", "Browse catalogue"));
        else {
            body.append("<div class='loan-stack'>");
            int count = 0;
            for (Loan loan : loans) {
                if (count++ == 4) break;
                body.append("<article class='loan-feature'><div class='loan-number'>").append(String.format("%02d", count)).append("</div><div><span class='status ").append(loan.isOverdue() ? "overdue" : "active").append("'>").append(loan.displayStatus()).append("</span><h3>").append(esc(loan.title())).append("</h3><p>").append(user.isAdmin() ? esc(loan.borrower()) + " · " : "").append("Due <strong>").append(loan.dueAt()).append("</strong></p></div><a href='/loans' aria-label='View loan'>↗</a></article>");
            }
            body.append("</div>");
        }
        body.append("</div><aside class='dashboard-aside'><span class='eyebrow'>QUICK ACCESS</span><h2>What would you<br>like to do?</h2><nav class='quick-links'><a href='/catalog'><span>01</span>Search the catalogue<b>→</b></a>");
        if (user.isAdmin()) {
            body.append("<a href='/admin/books'><span>02</span>Add or edit a book<b>→</b></a><a href='/admin/activity'><span>03</span>Review activity log<b>→</b></a>");
        } else {
            body.append("<a href='/reservations'><span>02</span>Manage reservations<b>→</b></a><a href='/loans'><span>03</span>Return a borrowed book<b>→</b></a>");
        }
        body.append("</nav><div class='policy-note'><b>LOAN POLICY</b><p>Standard loans last 14 days. Return a copy through the loan register when reading is complete.</p></div></aside></section>");
        return layout(user, "Overview", "dashboard", body.toString(), message, error, csrf, repository);
    }

    private static String metric(String label, int value, String number) { return metric(label, value, number, ""); }
    private static String metric(String label, int value, String number, String suffix) {
        return "<article class='metric'><span>" + number + " / " + esc(label) + "</span><strong>" + value + "<small>" + esc(suffix) + "</small></strong></article>";
    }

    private static String emptyState(String title, String text, String href, String action) {
        return "<div class='empty-state'><span>∅</span><h3>" + esc(title) + "</h3><p>" + esc(text) + "</p><a class='button' href='" + href + "'>" + esc(action) + " →</a></div>";
    }

    public static String catalog(User user, LibraryRepository repository, String query, String category,
                                 String availability, String message, String error, String csrf) {
        List<Book> books = repository.listBooks(query, category, availability);
        StringBuilder body = new StringBuilder("<section class='page-heading compact'><div><span class='eyebrow'>COLLECTION DISCOVERY / LIVE AVAILABILITY</span><h1>Catalogue index.</h1></div><p>Search by title, author or ISBN. Filter by discipline and availability, then open a record for full holdings information.</p></section>");
        body.append("<form class='filter-bar' method='get' action='/catalog'><label class='search-field'><span>SEARCH THE COLLECTION</span><input name='q' value='").append(esc(query)).append("' placeholder='Title, author or ISBN' aria-label='Search catalogue'></label>");
        body.append("<label><span>DISCIPLINE</span><select name='category'><option value=''>All disciplines</option>");
        for (String item : repository.categories()) body.append("<option value='").append(esc(item)).append("'").append(selected(category, item)).append(">").append(esc(item)).append("</option>");
        body.append("</select></label><label><span>AVAILABILITY</span><select name='availability'><option value=''>All copies</option><option value='available'").append(selected(availability, "available")).append(">Available now</option><option value='unavailable'").append(selected(availability, "unavailable")).append(">On loan</option></select></label><button class='button dark' type='submit'>Apply filters →</button><a class='text-button reset-link' href='/catalog'>Reset</a></form>");
        body.append("<div class='result-line'><span>").append(books.size()).append(" CATALOGUE RECORD").append(books.size() == 1 ? "" : "S").append("</span><span>Availability updates after each transaction</span></div>");
        if (books.isEmpty()) body.append(emptyState("No matching records", "Change the search terms or reset the filters to see the complete collection.", "/catalog", "Reset catalogue"));
        else {
            body.append("<div class='table-wrap'><table class='data-table catalogue-table'><thead><tr><th>REF.</th><th>BIBLIOGRAPHIC RECORD</th><th>DISCIPLINE</th><th>LOCATION</th><th>COPIES</th><th>STATUS</th><th>ACTION</th></tr></thead><tbody>");
            int index = 1;
            for (Book book : books) {
                body.append("<tr><td class='mono'>CL-").append(String.format("%04d", book.id())).append("</td><td><details class='record-details'><summary><b>").append(esc(book.title())).append("</b><span>").append(esc(book.author())).append(" · ").append(book.publicationYear()).append("</span></summary><div class='record-metadata'><dl><dt>ISBN</dt><dd>").append(esc(book.isbn())).append("</dd><dt>Publisher</dt><dd>").append(esc(book.publisher())).append("</dd><dt>Catalogue number</dt><dd>CL-").append(String.format("%04d", book.id())).append("</dd></dl></div></details></td><td>").append(esc(book.category())).append("</td><td class='mono'>").append(esc(book.location())).append("</td><td><b>").append(book.availableCopies()).append("</b> / ").append(book.totalCopies()).append("</td><td><span class='status ").append(book.availableCopies() > 0 ? "available" : "unavailable").append("'>").append(book.availability()).append("</span></td><td>");
                if (!user.isAdmin()) {
                    String action = book.availableCopies() > 0 ? "Borrow" : "Reserve";
                    String dialog = book.availableCopies() > 0 ? "borrow-dialog" : "reserve-dialog";
                    body.append("<button class='table-action' type='button' data-dialog-open='").append(dialog).append("' data-book-id='").append(book.id()).append("' data-book-title='").append(esc(book.title())).append("'>").append(action).append(" →</button>");
                } else body.append("<a class='table-action' href='/admin/books?q=").append(url(book.isbn())).append("'>Manage →</a>");
                body.append("</td></tr>");
            }
            body.append("</tbody></table></div>");
        }
        if (!user.isAdmin()) {
            body.append(confirmDialog("borrow-dialog", "Borrow this title?", "The loan will begin today and the due date will be 14 days later.", "/loans/borrow", csrf, "Confirm borrowing", "bookId"));
            body.append(confirmDialog("reserve-dialog", "Reserve this title?", "A waiting reservation will be added because no copy is currently available.", "/reservations/create", csrf, "Confirm reservation", "bookId"));
        }
        return layout(user, "Catalogue", "catalog", body.toString(), message, error, csrf, repository);
    }

    private static String selected(String actual, String expected) { return expected.equals(actual) ? " selected" : ""; }

    private static String confirmDialog(String id, String title, String description, String action, String csrf,
                                        String submit, String idField) {
        return "<dialog id='" + id + "' class='modal'><form method='post' action='" + action + "'><button class='modal-close' type='button' data-dialog-close aria-label='Close'>×</button><span class='eyebrow'>CIRCULATION CONFIRMATION</span><h2>" + esc(title) + "</h2><p class='modal-book-title' data-dialog-book></p><p>" + esc(description) + "</p>" + hidden(csrf) + "<input type='hidden' name='" + idField + "' data-dialog-id><div class='modal-actions'><button class='button' type='button' data-dialog-close>Cancel</button><button class='button dark' type='submit'>" + esc(submit) + " →</button></div></form></dialog>";
    }

    public static String loans(User user, LibraryRepository repository, String status, String message, String error, String csrf) {
        List<Loan> loans = repository.listLoans(user.isAdmin() ? null : user.id(), status);
        StringBuilder body = new StringBuilder("<section class='page-heading compact'><div><span class='eyebrow'>CIRCULATION REGISTER / DUE DATES</span><h1>").append(user.isAdmin() ? "All loans." : "My loans.").append("</h1></div><p>").append(user.isAdmin() ? "Review every student's active and returned loans. Staff can record a return directly in the register." : "Active loans appear first. Record a return when the physical copy has been handed back to the library.").append("</p></section>");
        body.append("<form class='subfilter' method='get' action='/loans'><span>FILTER REGISTER</span><select name='status' aria-label='Filter loan status'><option value=''>All statuses</option><option value='ACTIVE'").append(selected(status, "ACTIVE")).append(">Active</option><option value='overdue'").append(selected(status, "overdue")).append(">Overdue</option><option value='RETURNED'").append(selected(status, "RETURNED")).append(">Returned</option></select><button class='button' type='submit'>Apply →</button><a href='/loans' class='text-button'>Reset</a><span class='register-count'>").append(loans.size()).append(" RECORDS</span></form>");
        if (loans.isEmpty()) body.append(emptyState("No loans in this view", "Choose another status or search the catalogue for a new title.", "/catalog", "Open catalogue"));
        else {
            body.append("<div class='table-wrap'><table class='data-table'><thead><tr><th>LOAN</th>");
            if (user.isAdmin()) body.append("<th>BORROWER</th>");
            body.append("<th>TITLE</th><th>BORROWED</th><th>DUE DATE</th><th>RETURNED</th><th>STATUS</th><th>ACTION</th></tr></thead><tbody>");
            for (Loan loan : loans) {
                body.append("<tr><td class='mono'>LN-").append(String.format("%05d", loan.id())).append("</td>");
                if (user.isAdmin()) body.append("<td><b>").append(esc(loan.borrower())).append("</b><small class='cell-sub'>").append(esc(loan.username())).append("</small></td>");
                body.append("<td><b>").append(esc(loan.title())).append("</b><small class='cell-sub'>").append(esc(loan.isbn())).append("</small></td><td>").append(loan.borrowedAt()).append("</td><td><strong>").append(loan.dueAt()).append("</strong></td><td>").append(loan.returnedAt() == null ? "—" : loan.returnedAt()).append("</td><td><span class='status ").append(loan.isOverdue() ? "overdue" : loan.status().toLowerCase()).append("'>").append(loan.displayStatus()).append("</span></td><td>");
                if ("ACTIVE".equals(loan.status())) body.append("<button class='table-action' type='button' data-dialog-open='return-dialog' data-loan-id='").append(loan.id()).append("' data-book-title='").append(esc(loan.title())).append("'>Record return →</button>");
                else body.append("<span class='muted'>Complete</span>");
                body.append("</td></tr>");
            }
            body.append("</tbody></table></div>");
        }
        body.append("<dialog id='return-dialog' class='modal'><form method='post' action='/loans/return'><button class='modal-close' type='button' data-dialog-close aria-label='Close'>×</button><span class='eyebrow'>RETURN CONFIRMATION</span><h2>Record this return?</h2><p class='modal-book-title' data-dialog-book></p><p>Confirm that the physical copy has been returned. Available stock will increase by one.</p>").append(hidden(csrf)).append("<input type='hidden' name='loanId' data-loan-field><div class='modal-actions'><button class='button' type='button' data-dialog-close>Cancel</button><button class='button dark' type='submit'>Confirm return →</button></div></form></dialog>");
        return layout(user, user.isAdmin() ? "All loans" : "My loans", "loans", body.toString(), message, error, csrf, repository);
    }

    public static String reservations(User user, LibraryRepository repository, String message, String error, String csrf) {
        List<Reservation> reservations = repository.listReservations(user.id());
        StringBuilder body = new StringBuilder("<section class='page-heading compact'><div><span class='eyebrow'>WAITING LIST / UNAVAILABLE TITLES</span><h1>Reservations.</h1></div><p>Reservations apply only to titles with no available copies. Waiting requests can be cancelled here; automatic email notification is not included in this version.</p></section>");
        if (reservations.isEmpty()) body.append(emptyState("No reservations yet", "Use Reserve on an unavailable catalogue record to join its waiting list.", "/catalog?availability=unavailable", "Find unavailable titles"));
        else {
            body.append("<div class='table-wrap'><table class='data-table'><thead><tr><th>REQUEST</th><th>TITLE</th><th>ISBN</th><th>RESERVED ON</th><th>STATUS</th><th>ACTION</th></tr></thead><tbody>");
            for (Reservation reservation : reservations) {
                body.append("<tr><td class='mono'>RS-").append(String.format("%05d", reservation.id())).append("</td><td><b>").append(esc(reservation.title())).append("</b></td><td class='mono'>").append(esc(reservation.isbn())).append("</td><td>").append(reservation.reservedAt()).append("</td><td><span class='status ").append(reservation.status().toLowerCase()).append("'>").append(reservation.status()).append("</span></td><td>");
                if ("WAITING".equals(reservation.status())) body.append("<button class='table-action' type='button' data-dialog-open='cancel-dialog' data-reservation-id='").append(reservation.id()).append("' data-book-title='").append(esc(reservation.title())).append("'>Cancel →</button>");
                else body.append("<span class='muted'>Closed</span>");
                body.append("</td></tr>");
            }
            body.append("</tbody></table></div>");
        }
        body.append("<dialog id='cancel-dialog' class='modal'><form method='post' action='/reservations/cancel'><button class='modal-close' type='button' data-dialog-close aria-label='Close'>×</button><span class='eyebrow'>RESERVATION CONFIRMATION</span><h2>Cancel this reservation?</h2><p class='modal-book-title' data-dialog-book></p><p>The waiting request will be closed. This action does not affect any loan.</p>").append(hidden(csrf)).append("<input type='hidden' name='reservationId' data-reservation-field><div class='modal-actions'><button class='button' type='button' data-dialog-close>Keep reservation</button><button class='button dark' type='submit'>Cancel reservation →</button></div></form></dialog>");
        return layout(user, "Reservations", "reservations", body.toString(), message, error, csrf, repository);
    }

    public static String adminBooks(User user, LibraryRepository repository, String query, String message, String error, String csrf) {
        List<Book> books = repository.listBooks(query, null, null);
        StringBuilder body = new StringBuilder("<section class='page-heading compact'><div><span class='eyebrow'>COLLECTION MANAGEMENT / STAFF ONLY</span><h1>Manage books.</h1></div><p>Create catalogue records and maintain bibliographic details or copy totals. Availability is recalculated from active loans when a total changes.</p></section>");
        body.append("<div class='admin-toolbar'><form method='get' action='/admin/books'><label><span>FIND A CATALOGUE RECORD</span><input name='q' value='").append(esc(query)).append("' placeholder='Title, author or ISBN'></label><button class='button' type='submit'>Search →</button><a class='text-button' href='/admin/books'>Reset</a></form><button class='button dark' type='button' data-dialog-open='add-book-dialog'>+ Add new book</button></div>");
        body.append("<div class='result-line'><span>").append(books.size()).append(" RECORDS IN VIEW</span><span>ISBN values cannot be changed after creation</span></div>");
        body.append("<div class='table-wrap'><table class='data-table'><thead><tr><th>REF.</th><th>TITLE / AUTHOR</th><th>ISBN</th><th>DISCIPLINE</th><th>LOCATION</th><th>AVAILABLE / TOTAL</th><th>ACTION</th></tr></thead><tbody>");
        for (Book book : books) {
            body.append("<tr><td class='mono'>CL-").append(String.format("%04d", book.id())).append("</td><td><b>").append(esc(book.title())).append("</b><small class='cell-sub'>").append(esc(book.author())).append("</small></td><td class='mono'>").append(esc(book.isbn())).append("</td><td>").append(esc(book.category())).append("</td><td class='mono'>").append(esc(book.location())).append("</td><td><strong>").append(book.availableCopies()).append(" / ").append(book.totalCopies()).append("</strong></td><td><button class='table-action' type='button' data-dialog-open='edit-book-dialog' data-edit-book data-book-id='").append(book.id()).append("' data-title='").append(esc(book.title())).append("' data-author='").append(esc(book.author())).append("' data-category='").append(esc(book.category())).append("' data-publisher='").append(esc(book.publisher())).append("' data-year='").append(book.publicationYear()).append("' data-location='").append(esc(book.location())).append("' data-copies='").append(book.totalCopies()).append("' data-isbn='").append(esc(book.isbn())).append("'>Edit →</button></td></tr>");
        }
        body.append("</tbody></table></div>");
        body.append("<dialog id='add-book-dialog' class='modal wide'><form method='post' action='/admin/books/add'><button class='modal-close' type='button' data-dialog-close aria-label='Close'>×</button><span class='eyebrow'>NEW CATALOGUE RECORD</span><h2>Add a book.</h2><p>All fields are required. Initial available copies equal the total number of copies.</p>").append(hidden(csrf)).append(bookFields(true)).append("<div class='modal-actions'><button class='button' type='button' data-dialog-close>Cancel</button><button class='button dark' type='submit'>Add catalogue record →</button></div></form></dialog>");
        body.append("<dialog id='edit-book-dialog' class='modal wide'><form method='post' action='/admin/books/edit'><button class='modal-close' type='button' data-dialog-close aria-label='Close'>×</button><span class='eyebrow'>EDIT CATALOGUE RECORD</span><h2>Update a book.</h2><p>ISBN <code data-edit-isbn></code> is retained. Total copies cannot be lower than copies currently on loan.</p>").append(hidden(csrf)).append("<input type='hidden' name='bookId' data-book-id-field>").append(bookFields(false)).append("<div class='modal-actions'><button class='button' type='button' data-dialog-close>Cancel</button><button class='button dark' type='submit'>Save changes →</button></div></form></dialog>");
        return layout(user, "Manage books", "books", body.toString(), message, error, csrf, repository);
    }

    private static String bookFields(boolean includeIsbn) {
        StringBuilder fields = new StringBuilder("<div class='form-grid'>");
        if (includeIsbn) fields.append(field("ISBN", "isbn", "text", "9780132350884", true));
        fields.append(field("Title", "title", "text", "Book title", true));
        fields.append(field("Author", "author", "text", "Author name", true));
        fields.append(field("Discipline", "category", "text", "e.g. Databases", true));
        fields.append(field("Publisher", "publisher", "text", "Publisher name", true));
        fields.append(field("Publication year", "year", "number", "2026", true));
        fields.append(field("Shelf location", "location", "text", "e.g. B-01-06", true));
        fields.append(field("Total copies", "copies", "number", "1", true));
        return fields.append("</div>").toString();
    }

    private static String field(String label, String name, String type, String placeholder, boolean required) {
        String extra = type.equals("number") ? (name.equals("year") ? " min='1000' max='2026'" : " min='0' max='999'") : " maxlength='180'";
        return "<label><span>" + esc(label) + "</span><input type='" + type + "' name='" + name + "' placeholder='" + esc(placeholder) + "'" + (required ? " required" : "") + extra + " data-field-" + name + "></label>";
    }

    public static String activity(User user, LibraryRepository repository, String message, String error, String csrf) {
        List<Activity> activities = repository.listActivity();
        StringBuilder body = new StringBuilder("<section class='page-heading compact'><div><span class='eyebrow'>AUDIT TRAIL / LAST 100 EVENTS</span><h1>Activity log.</h1></div><p>Authentication, circulation and catalogue changes are recorded with the responsible account and a server timestamp. This view is restricted to administrators.</p></section>");
        body.append("<div class='result-line'><span>").append(activities.size()).append(" AUDIT EVENTS</span><span>Most recent first</span></div><div class='table-wrap'><table class='data-table'><thead><tr><th>EVENT</th><th>TIMESTAMP</th><th>ACCOUNT</th><th>ACTION</th><th>DETAILS</th></tr></thead><tbody>");
        for (Activity item : activities) body.append("<tr><td class='mono'>EV-").append(String.format("%05d", item.id())).append("</td><td class='mono'>").append(esc(item.createdAt())).append("</td><td>").append(esc(item.username())).append("</td><td><span class='event-label'>").append(esc(item.action())).append("</span></td><td>").append(esc(item.details())).append("</td></tr>");
        body.append("</tbody></table></div>");
        return layout(user, "Activity", "activity", body.toString(), message, error, csrf, repository);
    }

    public static String error(int status, String message) {
        return head("Error " + status) + "<body class='error-page'><main><span class='eyebrow'>CAMPUS LIBRARY / REQUEST STATUS</span><h1>" + status + "</h1><h2>" + esc(message) + "</h2><p>The requested operation was not completed. Return to a safe page and try again.</p><a class='button dark' href='/dashboard'>Return to overview →</a></main></body></html>";
    }
}

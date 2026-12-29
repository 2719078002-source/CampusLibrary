package campus.library;

import campus.library.Models.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Optional;

public final class LibraryServlet extends HttpServlet {
    private final LibraryRepository repository;
    private final SecureRandom random = new SecureRandom();

    public LibraryServlet(LibraryRepository repository) { this.repository = repository; }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = path(req);
        if (path.startsWith("/assets/") || path.equals("/manifest.webmanifest") || path.equals("/sw.js") || path.equals("/favicon.svg")) {
            serveResource(path, resp);
            return;
        }
        if (path.equals("/health")) {
            resp.setContentType("application/json;charset=UTF-8");
            resp.getWriter().write("{\"status\":\"ok\",\"database\":\"mysql-compatible\",\"service\":\"campus-library\"}");
            return;
        }
        if (path.equals("/login")) {
            if (currentUser(req).isPresent()) { resp.sendRedirect("/dashboard"); return; }
            write(resp, Views.login(csrf(req.getSession(true)), flash(req, "error"), null));
            return;
        }
        Optional<User> user = currentUser(req);
        if (user.isEmpty()) { resp.sendRedirect("/login"); return; }
        if (path.equals("/")) { resp.sendRedirect("/dashboard"); return; }
        String message = flash(req, "message");
        String error = flash(req, "error");
        switch (path) {
            case "/dashboard" -> write(resp, Views.dashboard(user.get(), repository, message, error, csrf(req)));
            case "/catalog" -> write(resp, Views.catalog(user.get(), repository, req.getParameter("q"), req.getParameter("category"), req.getParameter("availability"), message, error, csrf(req)));
            case "/loans" -> write(resp, Views.loans(user.get(), repository, req.getParameter("status"), message, error, csrf(req)));
            case "/reservations" -> {
                if (user.get().isAdmin()) { resp.sendRedirect("/dashboard"); return; }
                write(resp, Views.reservations(user.get(), repository, message, error, csrf(req)));
            }
            case "/admin/books" -> {
                if (!allowAdmin(user.get(), resp)) return;
                write(resp, Views.adminBooks(user.get(), repository, req.getParameter("q"), message, error, csrf(req)));
            }
            case "/admin/activity" -> {
                if (!allowAdmin(user.get(), resp)) return;
                write(resp, Views.activity(user.get(), repository, message, error, csrf(req)));
            }
            default -> sendError(resp, 404, "Page not found");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = path(req);
        if (path.equals("/login")) { login(req, resp); return; }
        Optional<User> user = currentUser(req);
        if (user.isEmpty()) { sendError(resp, 401, "Authentication required"); return; }
        if (!validCsrf(req)) { sendError(resp, 403, "The form session expired. Please go back and retry."); return; }
        String destination = "/dashboard";
        try {
            switch (path) {
                case "/logout" -> {
                    repository.log(user.get().id(), "USER_LOGOUT", user.get().username());
                    req.getSession().invalidate();
                    resp.sendRedirect("/login");
                    return;
                }
                case "/loans/borrow" -> {
                    requireStudent(user.get());
                    flash(req, "message", repository.borrowBook(user.get().id(), longParam(req, "bookId")));
                    destination = "/loans";
                }
                case "/loans/return" -> {
                    flash(req, "message", repository.returnBook(user.get().id(), longParam(req, "loanId"), user.get().isAdmin()));
                    destination = "/loans";
                }
                case "/reservations/create" -> {
                    requireStudent(user.get());
                    flash(req, "message", repository.reserveBook(user.get().id(), longParam(req, "bookId")));
                    destination = "/reservations";
                }
                case "/reservations/cancel" -> {
                    requireStudent(user.get());
                    flash(req, "message", repository.cancelReservation(user.get().id(), longParam(req, "reservationId")));
                    destination = "/reservations";
                }
                case "/admin/books/add" -> {
                    requireAdmin(user.get());
                    flash(req, "message", repository.addBook(user.get().id(), required(req, "isbn"), required(req, "title"), required(req, "author"),
                        required(req, "category"), required(req, "publisher"), intParam(req, "year", 1000, LocalDate.now().getYear()),
                        required(req, "location"), intParam(req, "copies", 0, 999)));
                    destination = "/admin/books";
                }
                case "/admin/books/edit" -> {
                    requireAdmin(user.get());
                    flash(req, "message", repository.updateBook(user.get().id(), longParam(req, "bookId"), required(req, "title"), required(req, "author"),
                        required(req, "category"), required(req, "publisher"), intParam(req, "year", 1000, LocalDate.now().getYear()),
                        required(req, "location"), intParam(req, "copies", 0, 999)));
                    destination = "/admin/books";
                }
                default -> { sendError(resp, 404, "Action not found"); return; }
            }
        } catch (LibraryRepository.BusinessException | IllegalArgumentException ex) {
            flash(req, "error", ex.getMessage());
            destination = switch (path) {
                case "/loans/borrow", "/reservations/create" -> "/catalog";
                case "/admin/books/add", "/admin/books/edit" -> "/admin/books";
                default -> destination;
            };
        } catch (Exception ex) {
            System.err.println("Request failed: " + path + " · " + ex.getMessage());
            flash(req, "error", "The operation could not be completed. Please retry or contact the administrator.");
        }
        resp.sendRedirect(destination);
    }

    private void login(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!validCsrf(req)) { sendError(resp, 403, "The login form expired. Please retry."); return; }
        String username = req.getParameter("username") == null ? "" : req.getParameter("username").trim();
        String password = req.getParameter("password") == null ? "" : req.getParameter("password");
        Optional<User> user = repository.authenticate(username, password.toCharArray());
        if (user.isEmpty()) {
            write(resp, Views.login(csrf(req.getSession(true)), "The username or password is incorrect.", username));
            return;
        }
        req.getSession().invalidate();
        HttpSession session = req.getSession(true);
        session.setAttribute("userId", user.get().id());
        byte[] token = new byte[24]; random.nextBytes(token);
        session.setAttribute("csrf", Base64.getUrlEncoder().withoutPadding().encodeToString(token));
        repository.log(user.get().id(), "USER_LOGIN", user.get().username() + " signed in");
        resp.sendRedirect("/dashboard");
    }

    private Optional<User> currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) return Optional.empty();
        return repository.findUser((Long) session.getAttribute("userId"));
    }

    private boolean validCsrf(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) return false;
        Object expected = session.getAttribute("csrf");
        String supplied = req.getParameter("csrf");
        return expected != null && expected.equals(supplied);
    }

    private String csrf(HttpSession session) {
        if (session.getAttribute("csrf") == null) {
            byte[] token = new byte[24]; random.nextBytes(token);
            session.setAttribute("csrf", Base64.getUrlEncoder().withoutPadding().encodeToString(token));
        }
        return (String) session.getAttribute("csrf");
    }

    public static String csrf(HttpServletRequest req) { return (String) req.getSession(true).getAttribute("csrf"); }

    private String required(HttpServletRequest req, String name) {
        String value = req.getParameter(name);
        if (value == null || value.trim().isEmpty()) throw new IllegalArgumentException("All required fields must be completed.");
        String trimmed = value.trim();
        if (trimmed.length() > 180) throw new IllegalArgumentException("A text field exceeds the permitted length.");
        return trimmed;
    }

    private long longParam(HttpServletRequest req, String name) {
        try { return Long.parseLong(req.getParameter(name)); }
        catch (Exception ex) { throw new IllegalArgumentException("The selected record is invalid."); }
    }

    private int intParam(HttpServletRequest req, String name, int min, int max) {
        try {
            int value = Integer.parseInt(req.getParameter(name));
            if (value < min || value > max) throw new IllegalArgumentException(name + " must be between " + min + " and " + max + ".");
            return value;
        } catch (NumberFormatException ex) { throw new IllegalArgumentException(name + " must be a whole number."); }
    }

    private void requireStudent(User user) {
        if (user.isAdmin()) throw new LibraryRepository.BusinessException("This action is available to student accounts.");
    }

    private void requireAdmin(User user) {
        if (!user.isAdmin()) throw new LibraryRepository.BusinessException("Administrator permission is required.");
    }

    private boolean allowAdmin(User user, HttpServletResponse resp) throws IOException {
        if (user.isAdmin()) return true;
        sendError(resp, 403, "Administrator permission is required");
        return false;
    }

    private void flash(HttpServletRequest req, String key, String value) { req.getSession(true).setAttribute(key, value); }

    private String flash(HttpServletRequest req, String key) {
        HttpSession session = req.getSession(true);
        Object value = session.getAttribute(key);
        session.removeAttribute(key);
        return value == null ? null : value.toString();
    }

    private String path(HttpServletRequest req) {
        String uri = req.getRequestURI();
        return uri.length() > 1 && uri.endsWith("/") ? uri.substring(0, uri.length() - 1) : uri;
    }

    private void write(HttpServletResponse resp, String html) throws IOException {
        resp.setContentType("text/html;charset=UTF-8");
        resp.getWriter().write(html);
    }

    private void sendError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        write(resp, Views.error(status, message));
    }

    private void serveResource(String path, HttpServletResponse resp) throws IOException {
        String resource = path.equals("/manifest.webmanifest") || path.equals("/sw.js") || path.equals("/favicon.svg") ? "/assets" + path : path;
        try (InputStream input = LibraryServlet.class.getResourceAsStream(resource)) {
            if (input == null) { resp.sendError(404); return; }
            String contentType = path.endsWith(".css") ? "text/css" : path.endsWith(".js") ? "text/javascript" :
                path.endsWith(".svg") ? "image/svg+xml" : path.endsWith(".png") ? "image/png" : "application/manifest+json";
            resp.setContentType(contentType + ";charset=UTF-8");
            resp.setHeader("Cache-Control", "public, max-age=3600");
            input.transferTo(resp.getOutputStream());
        }
    }
}

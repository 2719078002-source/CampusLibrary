package campus.library;

import ch.vorburger.mariadb4j.DB;
import ch.vorburger.mariadb4j.DBConfigurationBuilder;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Database implements AutoCloseable {
    private DB embedded;
    private String url;
    private String username;
    private String password;

    public void start() throws Exception {
        String externalUrl = System.getenv("DB_URL");
        if (externalUrl != null && !externalUrl.isBlank()) {
            url = externalUrl;
            username = System.getenv().getOrDefault("DB_USER", "root");
            password = System.getenv().getOrDefault("DB_PASSWORD", "");
        } else {
            DBConfigurationBuilder config = DBConfigurationBuilder.newBuilder();
            config.setPort(3307);
            config.setBaseDir(new File("/tmp/campus-library-mariadb"));
            config.setDataDir(new File("/tmp/campus-library-mariadb-data"));
            config.addArg("--character-set-server=utf8mb4");
            config.addArg("--collation-server=utf8mb4_unicode_ci");
            embedded = DB.newEmbeddedDB(config.build());
            embedded.start();
            try {
                embedded.createDB("campus_library");
            } catch (Exception ignored) {
                // The database already exists when the embedded instance is restarted.
            }
            url = config.getURL("campus_library").replace("jdbc:mariadb:", "jdbc:mysql:") + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
            username = "root";
            password = "";
        }
        try (Connection connection = getConnection()) {
            if (!connection.isValid(10)) throw new SQLException("Database connection is not valid");
        }
        System.out.println("Database ready: " + url.replaceAll("\\?.*", ""));
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    @Override
    public void close() {
        if (embedded != null) {
            try { embedded.stop(); } catch (Exception ignored) {}
        }
    }
}

package campus.library;

import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;

public final class LibraryApplication {
    private LibraryApplication() {}

    public static void main(String[] args) throws Exception {
        Database database = new Database();
        database.start();
        LibraryRepository repository = new LibraryRepository(database);
        repository.initialise();

        Server server = new Server();
        ServerConnector connector = new ServerConnector(server);
        connector.setHost("0.0.0.0");
        connector.setPort(Integer.parseInt(System.getenv().getOrDefault("PORT", "3000")));
        server.addConnector(connector);

        ServletContextHandler context = new ServletContextHandler(ServletContextHandler.SESSIONS);
        context.setContextPath("/");
        context.addServlet(new ServletHolder(new LibraryServlet(repository)), "/");
        server.setHandler(context);
        server.setStopAtShutdown(true);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try { server.stop(); } catch (Exception ignored) {}
            database.close();
        }));
        server.start();
        System.out.println("Campus Library is available at http://localhost:" + connector.getPort());
        server.join();
    }
}

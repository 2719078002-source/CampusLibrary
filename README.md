# Campus Library Borrowing System

HP2R48 / Graduation Unit 2  
Student: Zhangxuanming (stu0253027)  
Tutor: Na Han

A runnable Java Servlet/JDBC library application with student and administrator workspaces. The assessment runtime uses MariaDB 11.4.5 through the MySQL protocol and MySQL Connector-J. An external MySQL-compatible database can be selected with environment variables.

## Implemented functions

- PBKDF2 password hashing, session authentication, role-based access and CSRF validation.
- Catalogue search by title, author or ISBN, discipline and availability filters, and bibliographic details.
- Transaction-safe 14-day borrowing, duplicate-loan prevention and stock decrement.
- Personal and global loan registers, overdue presentation and transaction-safe returns.
- Waiting reservations for unavailable titles, duplicate prevention and cancellation history.
- Administrator add/edit book forms, unique ISBN checks and on-loan-aware copy-total validation.
- Role dashboards, activity audit log, slide-out discipline index, responsive layout and basic PWA shell.
- Twenty-one real Chromium tests with screenshots and a structured final result: 21 passed, 0 failed.

Automatic email notification and automatic reservation queue promotion are intentionally identified as incomplete in the requirement evaluation.

## Demonstration accounts

| Role | Username | Password |
| --- | --- | --- |
| Student | `student` | `Library123!` |
| Administrator | `admin` | `Admin123!` |

These accounts are for local assessment only.

## Run locally

### Requirements

- JDK 17 (not only a JRE)
- Maven 3.9 or later
- Linux for the bundled embedded MariaDB runtime, or an external MySQL-compatible database on another operating system

### Embedded database mode (Linux)

```bash
mvn clean package
java -jar target/campus-library.jar
```

Open <http://localhost:3000/login>. The application starts MariaDB on port 3307, creates `campus_library`, initialises the schema and seeds demonstration data on the first run. Embedded runtime files are placed under `/tmp/campus-library-mariadb*`.

If a mounted workspace produces JAR packaging errors, direct build output to a local filesystem:

```bash
mvn -Dbuild.dir=/tmp/campus-library-build clean package
java -jar /tmp/campus-library-build/campus-library.jar
```

### External MySQL-compatible database

Create an empty database first:

```sql
CREATE DATABASE campus_library CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Set the connection values before starting the same JAR. The application creates the tables automatically, but it does not create the external database itself.

Linux/macOS:

```bash
export DB_URL='jdbc:mysql://localhost:3306/campus_library?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
export DB_USER='your_database_user'
export DB_PASSWORD='your_database_password'
java -jar target/campus-library.jar
```

Windows PowerShell:

```powershell
$env:DB_URL='jdbc:mysql://localhost:3306/campus_library?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
$env:DB_USER='your_database_user'
$env:DB_PASSWORD='your_database_password'
java -jar target/campus-library.jar
```

`PORT` can change the web port; the default is 3000.

## Verification evidence

- `evidence/browser-tests.js`: browser test source.
- `evidence/logs/browser-tests.log`: final structured result and executed actions.
- `evidence/logs/server.log`: actual application/database startup log.
- `evidence/screenshots/`: original captures for normal and error cases, every page and every pop-up.
- `diagrams/`: UML, architecture, ER, class, sequence and annotated instruction-manual images.
- `diagrams/generate_diagrams.py`: reproducible diagram/annotation generator (Python, Matplotlib and Pillow).

The browser suite assumes a freshly seeded assessment database because exact stock quantities are asserted. Do not reset any database containing real user data. With a fresh assessment instance and the server running, the suite can be executed using:

```bash
playwright-cli run-code --filename=evidence/browser-tests.js
```

## Source structure

- `LibraryApplication.java`: composition root and Jetty startup.
- `LibraryServlet.java`: GET/POST routes, sessions, roles, CSRF and validation.
- `Views.java`: escaped HTML pages and dialogs.
- `LibraryRepository.java`: JDBC queries and circulation transactions.
- `Database.java`: embedded/external JDBC configuration.
- `Models.java`: typed domain records.
- `Passwords.java`: PBKDF2 hashing and verification.
- `src/main/resources/assets/`: responsive CSS, interaction JavaScript and PWA resources.

## Operational limitations

This is an assessment prototype, not a production deployment. It does not include SMTP delivery, automatic reservation promotion, self-service account management, HTTPS configuration, managed secrets, scheduled backups or campus-scale load testing. These limitations are also stated in the Evaluation document.

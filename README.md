# UTix Java Console Application

A plain-text Java console companion to the UTix React site. Application records are stored in MySQL. The existing React project is left in place.

## What was reviewed

All three supplied PDFs were readable. Both UTix project documents and the Java course handout were extracted and reviewed in full. The existing UTix source files reviewed were `src/pages/Pages.jsx`, `src/App.jsx`, `src/components/Layout.jsx`, `src/store/store.js`, `src/context/AuthContext.jsx`, `src/components/EventUI.jsx`, and `public/events.json`.

### Combined requirements and version differences

- Both UTix PDFs describe event discovery, keyword/category/date filtering, four categories, student accounts, ticket booking and cancellation, an organizer proposal form, About, and Contact.
- The later UTix document adds a separate organizer portal, Chitkara-domain checks, a proposal dashboard with total/pending/approved counts, status display, and proposal withdrawal. Those later requirements are included.
- The later PDF labels an administrator dashboard, database persistence, and QR tickets as **future scope**. MySQL persistence was required for this Java build. Per your latest request, new proposals are now automatically approved and published; the form's missing price field means they publish as free events. The SQL review workflow remains available for old pending records or manual corrections, but new submissions do not wait for it. QR tickets remain future scope; each ticket has a unique text reference.
- The current site lets an organizer remove non-approved proposals. The console app permits removal while pending or rejected; approved proposals are retained.
- The current site uses browser local storage for tickets, organizer accounts, proposals and messages, and browser SHA-256 for passwords. The console app replaces local storage with MySQL and replaces the fast digest with salted PBKDF2 password hashes. The supplied event dates and prices are carried over as historical **demo data**, not current event announcements. The event source contains no capacity values, so seeded capacities are `NULL` and capacity is displayed as unspecified.
- The website event prices use rupees; the console displays them as `INR`. It does not process payments.

## Java topics and the requested password feature

The console combines the UTix event workflows with selected newer Java topics for learning. Password hashing and masked input also use libraries or APIs outside the lecture 1-54 scope.

| Java concept/library | Handout lecture/topic |
|---|---|
| Classes, objects, methods, fields, `static`, encapsulated event data | Lectures 1-5: OOP foundations, classes/objects, methods, constructors, `this`/`static` |
| `String` validation/manipulation, formatting, `Integer.parseInt`, `double` wrapper conversion | Lectures 6-9: Strings, search/manipulation/formatting, wrapper classes |
| `try`, `catch`, `finally`, `SQLException`, `NumberFormatException`, recovery and input validation | Lectures 10-15: exceptions, propagation, debugging, input validation |
| `ArrayList` for event/ticket/proposal result sets | Lectures 16-19: Collections Framework and ArrayList |
| JDBC `Connection`, `DriverManager`, `PreparedStatement`, `ResultSet`, generated keys, CRUD, parameter binding | Lectures 34-42: JDBC connection, prepared statements, CRUD, ResultSet processing |
| JDBC transaction control with `setAutoCommit`, `commit`, and `rollback` | Lecture 16 lab and lectures 34-42: JDBC transactions / SQL database programming |
| `FileReader`, `BufferedReader`, `IOException`, and try-with-resources for local DB configuration | Lectures 51-54: file handling, text integration, and exception-safe resource handling |
| `Scanner` console input, `System.out` text menus | Lectures 1-15: integrated short console programs and validation practice |
| JLine terminal setup and masked input, `SecureRandom`, `PBEKeySpec`, `SecretKeyFactory`, PBKDF2-HMAC-SHA256, constant-time hash comparison | **Outside lectures 1-54**, added at your request for password sign-in and visible `*` masking |

### Newer Java topics used in this project

- **Inheritance and polymorphism:** `StudentAccount` and `OrganizerAccount` extend the abstract `AccountProfile`. Menus use the active profile's role label.
- **Interfaces:** student and organizer account types implement separate capabilities (`TicketBookingRole` and `ProposalSubmissionRole`), checked before booking or proposing.
- **Enums:** `ProposalStatus` represents pending, approved, and rejected states for dashboard labels and status counts.
- **Lambdas and streams:** event search filters, sorting, and pagination use stream operations and lambda expressions.
- **Multithreading:** `CompletableFuture.supplyAsync` performs in-memory event filtering and ordering on a worker thread.

For simplicity, event filtering currently loads all published events from MySQL before processing them on the worker thread. This suits the supplied project data; a large production event catalogue should do filtering and pagination in SQL.

The app uses a random 16-byte salt and PBKDF2-HMAC-SHA256 with 600,000 iterations. Only the salt and derived hash are stored; JLine shows one `*` for each password character as it is typed. This follows the current OWASP PBKDF2 guidance ([Password Storage Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html)); Java's `PBEKeySpec` accepts a `char[]` for password material ([Java 21 API](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/javax/crypto/spec/PBEKeySpec.html)). SQL placeholders are bound with `PreparedStatement`; user text is never concatenated into SQL.

This project uses inheritance, interfaces, an enum, lambdas, streams, and a worker thread as practice features. Java source is split into clearly named class files under `src/utix`; the source files contain no comments.

### Existing email-only accounts

Accounts created by the previous email-only version have no password to migrate. The migration script preserves those rows and leaves their new password fields `NULL`; sign-in fails closed for them. For an account with tickets or proposals, have the database owner arrange a verified password reset. If it has no linked records and is disposable demo data, the owner can remove that old account so it can be registered again. The app never accepts an email-only login as a password reset.

## Features

- Compact UTix welcome header and public menu; event listings appear when a user chooses Home or Browse. The console uses consistent indentation and green success, red error, cyan heading, and yellow prompt colors. VS Code Terminal provides ANSI color support.
- Browse and search by title, description, or category; filter by the four site categories and an exact `DD-MM-YYYY` date; malformed dates and empty results have clear responses. Results are paginated 10 at a time.
- Event details show date, time, venue, description, category, price, and availability when capacity exists.
- Student and organizer accounts are separate; both accept only valid `@chitkara.edu.in` addresses, require password confirmation at sign-up, and reject duplicate emails. Passwords are stored as salted PBKDF2 hashes, never plaintext.
- Student bookings are stored in MySQL with a unique `UTX########` reference, a transaction, duplicate-active-booking protection, capacity checking when defined, ticket listing, and confirmed cancellation. Cancelling restores a capacity slot. A student may book again after cancellation.
- Organizer submissions are stored as `APPROVED` and published immediately when submitted. The organizer dashboard shows only that organizer's proposals and counts for total, pending, approved, and rejected. Organizers can remove pending or rejected proposals, but not approved ones.
- The reviewer SQL workflow can handle older pending items or manual corrections. New proposals do not wait for a reviewer; they publish as free events because the proposal form has no price field.
- About UTix, support information, and a MySQL-backed enquiry form with optional phone.
- No payment processing or QR scanning is included.

## Project files

- `src/utix/Main.java` - application entry point, configuration loading, database connection, and schema checks.
- `src/utix/UtixApplication.java` - public, student, and organizer menus.
- `src/utix/ConsoleUI.java` - terminal colors, prompts, date/time validation, and password masking.
- `src/utix/EventService.java` - event search, details, ticket booking, ticket listing, and cancellation.
- `src/utix/AccountService.java` - student and organizer sign-up, sign-in, and password hashing.
- `src/utix/OrganizerService.java` - proposal submission and organizer dashboard.
- `src/utix/ContactService.java` - About page and contact enquiries.
- `src/utix/AccountProfile.java`, `StudentAccount.java`, `OrganizerAccount.java`, `TicketBookingRole.java`, and `ProposalSubmissionRole.java` - account types and role abilities.
- `src/utix/Event.java`, `ProposalStatus.java`, `PasswordData.java`, and `InputEnded.java` - small data and status types.
- `database/utix_schema.sql` - database, tables, indexes, constraints, and sample event seed data.
- `database/utix_password_migration.sql` - one-time nullable password columns for existing email-only databases.
- `database/admin_review_workflow.sql` - optional reviewer workflow for old pending proposals or manual correction.
- `config.example.properties` - safe placeholder for the local connection file. Copy it to the ignored `config.local.properties` and edit that local copy.
- `run-utix.cmd` - compiles and runs UTix in the current VS Code terminal without opening another window or changing PowerShell's execution policy.
- `..\.vscode\tasks.json` - starts UTix automatically when the UTix project folder opens in VS Code.
- `lib\` - MySQL Connector/J and the JLine/JNA jars for database access and masked password entry.
- `.gitignore` - ignores local secrets, JDBC jars, and compiled output.

## Setup on Windows

Requirements: JDK 21 (the course handout's recommended JDK), MySQL Server 8.0.16 or newer, and the official MySQL Connector/J JDBC driver. Connector/J is a platform-independent JAR; the MySQL download page provides the current GA ZIP distribution and installation documentation: [Connector/J download](https://dev.mysql.com/downloads/connector/j/) and [installation instructions](https://dev.mysql.com/doc/connector-j/en/connector-j-binary-installation.html). Place `mysql-connector-j-<version>.jar` in `lib`. The JLine/JNA jars for masked password entry are included in the project `lib` folder. All jars are loaded from that folder by `run-utix.cmd`.

1. Open MySQL Workbench or a MySQL command prompt, then run `database\utix_schema.sql`. The script creates the `utix` database and seeds six historical demo events from `public/events.json`. If this is an existing email-only UTix database, run `database\utix_password_migration.sql` once instead of recreating the tables.
2. Create a local application user (choose your own password; do not commit it):

   ```sql
   CREATE USER 'utix_app'@'localhost' IDENTIFIED BY 'choose-a-local-password';
   GRANT SELECT, INSERT ON utix.students TO 'utix_app'@'localhost';
   GRANT SELECT, INSERT ON utix.organizers TO 'utix_app'@'localhost';
   GRANT SELECT, INSERT ON utix.events TO 'utix_app'@'localhost';
   GRANT SELECT, INSERT, UPDATE ON utix.bookings TO 'utix_app'@'localhost';
   GRANT SELECT, INSERT, DELETE ON utix.event_proposals TO 'utix_app'@'localhost';
   GRANT INSERT ON utix.contact_messages TO 'utix_app'@'localhost';
   ```

   If that user already exists, use `ALTER USER` to set its local password and rerun the `GRANT` statements to add any missing privileges. New proposal approval is handled by the app within a transaction; no reviewer account is needed for new submissions. Use an authorized database administrator only for the optional old-pending review script.
3. Copy `config.example.properties` to `config.local.properties` in `java-console`. Edit the local copy with the MySQL user and password you chose. `config.local.properties` is ignored by Git. Example:

   ```properties
   UTIX_DB_URL=jdbc:mysql://localhost:3306/utix?useSSL=false&serverTimezone=UTC
   UTIX_DB_USER=utix_app
   UTIX_DB_PASSWORD=your-local-password
   ```

4. Open the UTix project folder in VS Code. The `Start UTix Java Console` task starts automatically in its integrated terminal. If the folder is in Restricted Mode, trust it so the task can run. Keep all required JARs in `lib`. The app reads `config.local.properties` and does not print the configured password.

### Run in the VS Code terminal

After MySQL, the local config, and the JDBC JAR are set up, open the UTix project folder in VS Code. UTix starts automatically in the integrated terminal. To start it again without reopening the folder, choose **Terminal > Run Task > Start UTix Java Console**. Password prompts display one `*` per typed character, with backspace editing supported. Enter dates as `DD-MM-YYYY`; the database stores them in its standard date format. Choose `0` in the app to exit. If the task cannot find your JDK, set `JAVA_HOME` to a JDK 21 or newer folder.

## Sample workflow

1. Start UTix and choose `1` to see the welcome screen or `2` to search/filter events.
2. Choose student sign up with a Chitkara email and a password. The password is hidden as you type.
3. Browse an event, inspect the details, and confirm booking. The `UTX########` reference is stored in `bookings`.
4. Open My Tickets and cancel a booking; capacity is restored when an event has a limit.
5. Sign out, create an organizer account, and submit a proposal. It is approved and published as a free event in the same transaction; the organizer sees its approved status on the dashboard.
6. If the old database contains pending proposals, an authorized database owner may review those with `database/admin_review_workflow.sql`.
7. Send a contact enquiry; the row is saved in `contact_messages`.

## Troubleshooting connection errors

- If UTix reports that MySQL is not reachable, start the MySQL Server Windows service from the Services app or MySQL Installer. Confirm the configured host/port accepts a connection; the default URL uses `localhost:3306`. If MySQL uses another port, update `UTIX_DB_URL` in `config.local.properties`.
- If the configured account is rejected, check its username/password and the table grants above. Do not put application or reviewer passwords in source files.
- If the database or tables are missing, run `database/utix_schema.sql` in MySQL Workbench. UTix checks that the `events` table exists before it shows the menu.
- If the JDBC driver cannot be found, verify a MySQL Connector/J JAR is present in `lib`.
- Run `.\run-utix.cmd` from VS Code's integrated terminal. The script switches to the project folder so it can read `config.local.properties`.

## Schema and business rules

`students` and `organizers` have separate unique email constraints and salted password hashes. `events` holds seeded and published events. `bookings` references both student and event rows; a generated active-student key and unique index prevent duplicate active bookings for the same event while permitting rebooking after cancellation. Booking and cancellation lock the event row and use a JDBC transaction, so capacity checks and changes serialize for a given event. `event_proposals` records owner, details, automatic approval status, and review notes. Submitting a proposal and publishing its free event is one transaction. `contact_messages` stores support enquiries. Dates, category values, email suffixes, nonnegative prices and capacities have database constraints where supported by MySQL 8.

## Limitations

- Password hashing and console formatting are outside the earlier lecture 1-54 limit; they were added at your explicit request. New accounts use salted PBKDF2-HMAC-SHA256. Existing email-only accounts need an administrator-coordinated reset; the migration preserves them but they cannot sign in until their password fields are set.
- The `@chitkara.edu.in` check validates the address format and domain; it does not verify access to that mailbox.
- The PDF's admin dashboard is future scope and defines no admin identity mechanism. New proposals are auto-approved as requested; there is no built-in admin sign-in or hard-coded credential.
- QR ticket codes are future scope in the PDF; the current booking reference is text only.
- Supplied event dates are August-September 2026 demo data and may be in the past. They remain visible as project examples and are not represented as live campus events.
- Capacity was not present in the source event data; seeded values are unspecified. No payment is processed.
- Run against MySQL 8.0.16+ with InnoDB so table check constraints are enforced. The schema script itself has not been tested against a live MySQL server in this environment unless noted in the completion summary.

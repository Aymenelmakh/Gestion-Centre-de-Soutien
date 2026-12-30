# Gestion Centre de Soutien

Desktop application for managing a tutoring and academic support centre. The interface is built with JavaFX, business rules are implemented in Java services, and MySQL stores application data.

The application interface is in French. This README documents the current application, its setup, database, modules, roles, and development workflow.

## Windows x64

1. Install 64-bit Java 21 or newer and [prepare the MySQL database](#1-create-the-database).
2. Download [GestionCentre.exe](./GestionCentre.exe) and save [.env.example](./.env.example) as `.env` in the same folder. Fill in the database URL, username and password. Keep this file private.
3. Double-click `GestionCentre.exe`. JavaFX is included. Maven is only needed to rebuild the executable.

To refresh the executable after source changes, run `mvn -Pwindows "-Djavafx.platform=win" clean package` from the repository root.

## Linux x86-64

Install 64-bit Java 21 or newer and GTK 3, then [prepare MySQL](#1-create-the-database). Download [GestionCentre-linux](./GestionCentre-linux) and save [.env.example](./.env.example) as `.env` beside it. Set your database credentials and run these commands in the download folder.

```bash
chmod +x GestionCentre-linux
./GestionCentre-linux
```

JavaFX is included. To rebuild from source with Maven, run `./build-linux.sh` from the repository root.

## Contents

- [Features](#features)
- [Technology](#technology)
- [Requirements](#requirements)
- [Quick start](#quick-start)
- [Database setup and migrations](#database-setup-and-migrations)
- [Accounts and roles](#accounts-and-roles)
- [Application modules](#application-modules)
- [Business rules](#business-rules)
- [Project layout](#project-layout)
- [Build and tests](#build-and-tests)
- [Troubleshooting](#troubleshooting)

## Features

- First-run administrator setup and authenticated sign-in.
- Role-aware navigation for administrators, secretaries, and teachers.
- Student, parent, teacher, subject, and course management.
- Teacher-to-subject assignments and parent links, including payer designation.
- Room, weekly time-slot, and dated session scheduling.
- Course enrollment with capacity checks and cancellation/reactivation.
- Session attendance with `PRESENT`, `ABSENT`, `RETARD`, and `EXCUSE` statuses, attendance summaries, and repeated-absence alerts.
- Invoices, monthly billing, discounts, payments, invoice status, and PDF receipts.
- Dashboard metrics, recent activity, upcoming sessions, attendance and room-occupancy indicators, and CSV export.
- Searchable navigation, responsive sidebar, and reduced-motion preference.

## Technology

| Area | Technology |
| --- | --- |
| Language | Java 21 |
| Desktop UI | JavaFX 21 (Controls and FXML) |
| Build | Maven |
| Database | MySQL 8+ with Connector/J |
| Password hashing | jBCrypt |
| Environment configuration | dotenv-java |
| PDF generation | Apache PDFBox |
| Tests | JUnit 5 |

## Requirements

- JDK 21. Set `JAVA_HOME` and make `java` and `mvn` available on `PATH`.
- Maven 3.8 or newer.
- MySQL 8 or a compatible MySQL server, with permission to create a database and tables.
- A desktop session supported by JavaFX. On Linux, install the system libraries required by your distribution's JavaFX runtime if they are not already present.

Check the installed Java and Maven versions:

```bash
java -version
mvn -version
```

## Quick start

### 1. Create the database

Create the database before importing the schema. The schema file selects a database named `gestion_centre_soutien`:

```sql
CREATE DATABASE gestion_centre_soutien
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

Import the complete schema from the repository root:

```bash
mysql -u root -p < database/schema.sql
```

If your database user is not `root`, substitute its username. The account in `.env` needs access to this database and permission to read and write its tables.

### 2. Configure the connection

Copy the sample environment file and set the credentials for your local MySQL server:

```bash
cp .env.example .env
```

Edit `.env`:

```dotenv
DB_URL=jdbc:mysql://localhost:3306/gestion_centre_soutien
DB_USER=your_mysql_user
DB_PASSWORD=your_mysql_password
```

The application loads these values from `.env` in the working directory. Keep real credentials out of source control; `.env` is ignored by Git.

### 3. Start the application

From the repository root:

```bash
mvn clean javafx:run
```

Maven downloads the project dependencies on the first run. On a new database, the application opens the administrator setup screen. Create the first administrator, then sign in. If an administrator already exists, the application opens the sign-in screen directly.

## Database setup and migrations

`database/schema.sql` is the complete schema for a **new** database. It defines these tables:

| Table | Purpose |
| --- | --- |
| `utilisateur` | Login accounts, roles, status, and optional teacher link |
| `enseignant` | Teacher records |
| `eleve` | Student records and school level |
| `parent` | Parent and guardian records |
| `eleve_parent` | Student-parent links and payer flag |
| `matiere` | Subjects |
| `enseignant_matiere` | Teacher-subject links |
| `cours` | Courses, teacher, subject, capacity, and price |
| `salle` | Rooms and capacity |
| `creneau` | Weekly course schedule and room |
| `seance` | A dated occurrence of a weekly time slot |
| `inscription` | Student enrollment and status for a course |
| `presence` | Attendance status for a student and session |
| `facture` | Invoice totals, discount, status, and issue date |
| `facture_ligne` | Invoice line items and billed month |
| `paiement` | Payments against invoices |

For an existing database, take a backup first and inspect the migration files before running them. The files in `database/migrations/` are incremental changes for older schema versions; they are not a setup script to run after importing the current full schema. In particular, `partie5_inscriptions_presences.sql` adds `date_inscription` and status constraints that are already present in `database/schema.sql`. Do not run that migration against the current schema as-is.

Migration files currently cover older billing columns (`002_facturation.sql`, `003_remises_mensualites.sql`), inscription dates (`004_inscription_date.sql`), and inscription/presence constraints (`partie5_inscriptions_presences.sql`). Review the actual structure of your database and apply only the missing changes in the order appropriate for that database. Keep the schema and a tested backup together when upgrading a deployed centre database.

`database/data.sql` contains optional development data. Review it before import and use it only in a database where its records are wanted; it is not required for first-run setup.

## Accounts and roles

Accounts are stored in `utilisateur`. Passwords created by the application are hashed with BCrypt. The first administrator is created through the first-run setup screen; there is no default username or password.

| Role | Access |
| --- | --- |
| `ADMIN` | Centre management, dashboard, billing, and user administration. |
| `SECRETAIRE` | Day-to-day centre management, dashboard, billing, enrollment, scheduling, and attendance. User administration is restricted to administrators. |
| `ENSEIGNANT` | Read-only access to centre and teaching modules, with attendance and course operations limited to the teacher's assigned courses. Billing and user administration are not available. |

The service layer also checks permissions for enrollment, attendance, billing, scheduling, and user-management operations; hiding a navigation item is not the only access check. A teacher account should be linked to its `enseignant` record in the account form.

## Application modules

Module names below match the French labels displayed in the application.

### Dashboard (`Tableau de bord`)

Shows student, teacher, and course counts; collected payments; recent activity; upcoming sessions; active enrollment trends over the last six months; attendance; and room occupancy. Users with access to financial totals can export a dashboard snapshot to CSV.

### Students and parents (`Élèves`, `Parents`)

Create, edit, search, and remove student records. Store a student's level and associate one or more parents/guardians. A linked parent can be marked as the payer used on invoice documents.

### Teachers, subjects, and courses (`Enseignants`, `Matières`, `Cours`)

Maintain teachers and subjects, link teachers to subjects, and define courses with a subject, teacher, maximum enrollment, and price. Courses are used by planning, enrollment, attendance, billing, and dashboard reports.

### Rooms and planning (`Planning`)

Manage rooms, recurring weekly time slots, and dated sessions. A time slot belongs to a course and room and has a weekday, start time, and end time. Sessions are specific dates generated from or added to those time slots. Teachers can consult planning; administrators and secretaries can manage it.

### Enrollment (`Inscriptions`)

Enroll students in courses, view active enrollments and available capacity, and cancel an enrollment. A cancelled enrollment can be reactivated when capacity permits. Enrollment is unique per student and course; capacity checks are serialized in the database transaction.

### Attendance (`Présences`)

Choose a course and session to display its active roster. Mark students present, absent, late (`RETARD`), or excused (`EXCUSE`), then save the changes. Bulk present/absent actions and reset are available. Attendance cannot be entered for a future session. The screen shows status counts and an attendance rate; excused absences are omitted from that rate. Repeated-absence warnings use a default threshold of three absences in a course.

Administrators and secretaries can generate sessions for a course over a date range of up to one year. Generation uses that course's weekly time slots and skips dates already present.

### Billing (`Factures`)

Create invoices for courses or other monthly services, preview monthly line items, apply percentage or fixed-amount discounts, record payments, inspect invoice balances/status, and cancel eligible invoices. Payment methods are cash (`ESPECES`), cheque (`CHEQUE`), and bank transfer (`VIREMENT`). Invoice statuses are unpaid (`IMPAYEE`), partial (`PARTIELLE`), paid (`PAYEE`), and cancelled (`ANNULEE`). Export a receipt as PDF. Billing follows the configured school calendar: July and August are excluded, one invoice cannot span two school years, and the supported end month depends on the student's level. The duration discount is 10% for a full school year and 5% for a period of at least five months that is shorter than a full year. An administrator is required to grant a manual discount above 20%; secretaries can grant up to 20%.

### User administration (`Administration`)

Administrators can create and manage staff login accounts, activate or deactivate access, edit roles, reset passwords, and link teacher accounts to teacher records.

## Business rules

- Login is allowed only for active accounts. Sign in with the account's login name or email address.
- Course capacity must be positive; a room must have positive capacity; a schedule's end time must be after its start time.
- A student can have only one enrollment record per course. The record can be active or cancelled.
- Attendance is unique for a student in a session. Only active students enrolled in that session's course appear on the attendance sheet.
- Teachers can see only courses assigned to their linked teacher record for teaching operations.
- Invoices have itemized charges, discount information, and payment history. Invoice status is maintained with the payment and cancellation operations.
- The school-year calendar excludes July and August. The second year of Moroccan baccalaureate billing ends in May; other supported levels end in June.

## Project layout

```text
.
├── database/
│   ├── schema.sql                 # Complete schema for a new database
│   ├── data.sql                   # Optional development records
│   └── migrations/                # Incremental SQL for older schemas
├── src/
│   ├── main/java/ma/ensam/gestioncentre/
│   │   ├── config/                # Database configuration
│   │   ├── controller/            # JavaFX screen controllers
│   │   ├── dao/                   # SQL and persistence
│   │   ├── model/                 # Domain objects
│   │   ├── security/              # Security-related code
│   │   ├── service/               # Business rules and workflows
│   │   ├── ui/                    # Shared UI, motion, icons, and background jobs
│   │   └── util/                  # Calendar and document helpers
│   ├── main/resources/
│   │   ├── fxml/                  # JavaFX screens and forms
│   │   ├── css/                   # Stylesheets
│   │   ├── fonts/                 # Bundled typefaces, when present
│   │   └── images/                # UI imagery
│   └── test/java/                 # Unit tests
├── .env.example                  # Local database configuration template
└── pom.xml                       # Maven dependencies and JavaFX launch config
```

The Java packages follow a layered structure: controllers handle UI events, services enforce business rules, DAOs execute SQL, and models carry domain data.

## Build and tests

Build the application without launching it:

```bash
mvn clean package
```

Run the automated tests:

```bash
mvn test
```

Launch the app:

```bash
mvn javafx:run
```

The project currently uses a classpath-based Maven layout and does not define a `module-info.java` file. The JavaFX Maven plugin uses `ma.ensam.gestioncentre.Main` as its entry point.

## Troubleshooting

### `Access denied for user` or communications link failure

Check that MySQL is running, the `DB_URL` points to the right host and database, the database exists, and the user/password in `.env` are correct. Confirm that this user has permissions on `gestion_centre_soutien`.

### `Unknown database 'gestion_centre_soutien'`

Create the database first, then import `database/schema.sql` as described in [Quick start](#quick-start).

### Missing column or table errors

The app's code and database schema need to be from compatible versions. For a fresh local setup, import the current `database/schema.sql`. For an existing database, inspect its columns and constraints and apply only the migrations it is missing; do not blindly import the full schema or rerun migrations.

### JavaFX native library or display errors

Use JDK 21 and run the application in a desktop session. Install the JavaFX native dependencies required by your operating system, and launch through `mvn javafx:run` so Maven supplies the configured JavaFX dependencies.

### `mvn` or Java version mismatch

Run `mvn -version` and confirm Maven is using JDK 21. Configure `JAVA_HOME` if Maven is picking up a different JDK.

### First-run screen does not appear

The first-run screen is selected when no administrator account exists in the database configured by `.env`. Verify the selected database and inspect the `utilisateur` table. If an administrator is already present, sign in with that account or use the account administration flow.

## Contributing

1. Create a feature branch from the current development branch.
2. Keep database changes in a migration and update `database/schema.sql` so fresh installations receive the same schema.
3. Keep permission checks and validation in services as well as presenting the appropriate UI state.
4. Run `mvn test` and `mvn clean package` before submitting changes.
5. Never commit `.env`, production credentials, or real student and billing information.

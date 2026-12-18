# PARKWISE — Smart Parking Management System

**PARKWISE** is a full-stack, commercial-grade Smart Parking Management web application built with **Java 17+**, **Spring Boot 3.3**, **Spring Security**, **Spring Data JPA / Hibernate**, **Thymeleaf**, **Bootstrap 5**, and **MySQL (`parkwise_db`)**.

It supports live parking bay availability, driver vehicle registration, slot reservations, gate check-in / check-out tracking, automatic hourly fee calculation, simulated payments & printable digital receipts, customer management, analytics reports, and CSV exports.

---

## 🌐 Live Demo

**Visit PARKWISE Live Website:**

https://parkwise-4qmr.onrender.com

## 💻 GitHub Repository

https://github.com/monotosh-portfolio/ParkWise

## 👨‍💻 Developer

Developed by Monotosh Ghosh

---
## Key Features

### Driver / Customer Portal
- **Live Facility Map & Available Slots (`/slots`)**: Filter bays in real time by vehicle type (`BIKE`, `CAR`, `SUV`), status (`AVAILABLE`, `RESERVED`, `OCCUPIED`), or zone/code.
- **Interactive Fee Estimator (`/#calculator`)**: Calculate expected parking costs before arriving (`Bike ₹10/hr`, `Car ₹20/hr`, `SUV ₹30/hr` — every started hour charged).
- **Driver Registration & Authentication (`/register`, `/login`)**: BCrypt password hashing, input validation, role-based access control, and CSRF-protected logout.
- **Vehicle Garage (`/vehicles`)**: Register and manage personal vehicles (`BIKE`, `CAR`, `SUV`) with plate number and model name.
- **Slot Reservation & Gate Operations (`/dashboard`)**: Reserve available bays, select from saved vehicles, check in on arrival, check out on exit, or cancel reservations.
- **Parking History & Printable Receipts (`/history`, `/payments`, `/receipt/{id}`)**: Searchable parking history, UPI/Card simulated payment settlement, and print-ready digital receipts.
- **Driver Profile (`/profile`)**: Update full name, 10-digit phone number, and password.

### Administrator Console
- **Operations Overview (`/admin`)**: Real-time KPIs (Total, Available, Reserved, Occupied bays, Customers, Paid Revenue), live lot map, and **Direct Gate Walk-In Entry**.
- **Parking Slot Management (`/admin/slots`)**: Add new bays, edit code/type/zone, filter slots, and safely retire available bays.
- **Bookings & Gate Control (`/admin/bookings`)**: Search and filter all bookings, process check-ins, check-outs, cancellations, and download CSV reports.
- **Payment Management (`/admin/payments`)**: Track collected vs. pending revenue, filter invoices, mark pending bills paid (`Cash`, `UPI`, `Card`), and export payments CSV.
- **Customer Management (`/admin/customers`)**: Search drivers, inspect customer profiles/vehicles/history, and enable or disable user accounts.
- **Reports & Statistics (`/admin/reports`)**: Category-wise revenue & occupancy breakdown, average parking duration, printable audit report, and CSV export.
- **Admin Profile (`/admin/profile`)**: Update administrator name, contact phone, and password.

---

## Technology Stack

| Layer | Technology |
|---|---|
| Backend | Java 17+, Spring Boot 3.3.5 (Web MVC, Security, Data JPA, Validation, Actuator) |
| Frontend | Thymeleaf, HTML5, CSS3, Bootstrap 5.3.3, Bootstrap Icons, Vanilla JavaScript |
| Database | MySQL 8 / MariaDB (`parkwise_db` for XAMPP local dev); PostgreSQL/MySQL via env vars for cloud |
| Build & Deploy | Apache Maven, `run.bat` / `run.sh`, Docker (`Dockerfile`), Render (`render.yaml`) |

---

## Default Demo Accounts

Created automatically on first startup (with BCrypt-encrypted passwords):

| Role | Email | Password |
|---|---|---|
| **Admin** | `admin@parkwise.com` | `Admin@123` |
| **Driver (User)** | `user@parkwise.com` | `User@123` |

---

## Local Setup & Running on Windows (XAMPP + VS Code)

### Prerequisites
1. **Java JDK 17 or 21** (e.g., Eclipse Adoptium Temurin JDK): verify with `java -version`
2. **Apache Maven 3.8+**: add Maven's `bin` folder to Windows `PATH` and verify with `mvn -version`
3. **XAMPP for Windows**: includes Apache + MySQL/MariaDB + phpMyAdmin
4. **VS Code** with **Extension Pack for Java** (`vscjava.vscode-java-pack`)

### Step-by-Step Guide
1. **Extract** `PARKWISE_FINAL.zip` and open the `PARKWISE` folder in **VS Code** (`File` -> `Open Folder...`).
2. **Start XAMPP Control Panel** and click **Start** next to **Apache** and **MySQL**.
3. Click **Admin** next to MySQL (or open `http://localhost/phpmyadmin` in your browser).
4. In **phpMyAdmin**, click the **Import** tab -> **Choose File** -> select `database/parkwise_db.sql` -> click **Import**.
   *(The app also creates `parkwise_db` automatically if it does not exist yet.)*
5. **Database Settings**: `src/main/resources/application.properties` defaults to XAMPP's standard credentials (`username=root`, empty password, `parkwise_db`). If your MySQL has a custom password, set environment variables in PowerShell before running:
   ```powershell
   $env:DB_USERNAME="root"
   $env:DB_PASSWORD="your_mysql_password"
   ```
6. **Run the Application**:
   - **Easiest way**: Double-click `run.bat` inside the `PARKWISE` folder.
   - **Or in VS Code Terminal**:
     ```powershell
     mvn spring-boot:run
     ```
7. Open your browser and visit: **`http://localhost:8080`**

---

## Environment Variables (Security & Production)

Never commit real database passwords to Git. `application.properties` reads from environment variables with safe local defaults:

| Variable | Description | Local Default |
|---|---|---|
| `PORT` | HTTP server port | `8080` |
| `DB_URL` | JDBC database URL | `jdbc:mysql://localhost:3306/parkwise_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata` |
| `DB_USERNAME` | Database username | `root` |
| `DB_PASSWORD` | Database password | *(empty string for XAMPP)* |
| `JPA_DDL_AUTO` | Hibernate schema mode | `update` |

> **Cloud tip:** `ParkwiseApplication` also automatically converts cloud `DATABASE_URL` values (`postgres://...`, `postgresql://...`, `mysql://...`) to JDBC format if `DB_URL` is not explicitly set.

---

## Pushing to GitHub

```bash
git init
git add .
git commit -m "Initial commit: Complete PARKWISE Smart Parking Management System"
git branch -M main
git remote add origin https://github.com/<your-username>/PARKWISE.git
git push -u origin main
```

---

## Deploying Live on Render

Because Render deploys Java/Spring Boot applications via **Docker**, this repository includes a production multi-stage `Dockerfile` and `render.yaml`.

1. Push the project to a public (or private) GitHub repository.
2. Log in to **Render** (`https://render.com`) -> click **New +** -> **Web Service** -> connect your GitHub repository.
3. Render automatically detects `Dockerfile` (Runtime: **Docker**).
   - **Health Check Path**: `/actuator/health`
   - **Maven Build Command (inside Dockerfile)**: `mvn -B clean package -DskipTests`
   - **Start Command (inside Dockerfile)**: `java -Dserver.port=${PORT:-8080} -jar app.jar`
4. Add a managed database (Render PostgreSQL or an external cloud MySQL such as Aiven/TiDB/Railway) and configure **Environment Variables** in Render:
   - `DB_URL` = `jdbc:mysql://<host>:<port>/parkwise_db?useSSL=true&serverTimezone=UTC` *(or `jdbc:postgresql://<host>:5432/<dbname>` if using PostgreSQL)*
   - `DB_USERNAME` = `<your-db-user>`
   - `DB_PASSWORD` = `<your-db-password>`
   - `JPA_DDL_AUTO` = `update`
5. Click **Deploy Web Service** and wait for the build to complete.

---

## OOP Concepts Demonstrated

| Concept | Implementation |
|---|---|
| **Encapsulation** | Private fields with controlled getters/mutators across all entities |
| **Inheritance** | Entities extend `BaseEntity`; `Bike`, `Car`, `Suv` extend `Tariff` |
| **Abstraction** | Abstract classes `BaseEntity` and `Tariff` |
| **Polymorphism** | `Tariff.of(type).calculate(...)` dispatches vehicle-specific hourly rates |
| **Interfaces** | `FeeCalculator` interface and Spring Data JPA repository interfaces |
| **Method Overloading** | `calculate(long minutes)` and `calculate(LocalDateTime entry, LocalDateTime exit)` |
| **Method Overriding** | `hourlyRate()`, `label()`, and `calculate(...)` in `Tariff` subclasses |
| **Exception Handling** | `ParkingException` and centralized `GlobalExceptionHandler` |
| **Collections & Streams** | `EnumMap` in `Tariff`, `List`, `Map`, and Java Streams in controllers |

---

## Running Automated Tests

```bash
mvn test
```

Automated integration tests run against an in-memory H2 database (`src/test/resources/application-test.properties`) and verify authentication, registration, slot management, bookings, entry/exit, fee calculations, payments, customer management, and profile updates.

# Storage Management System (SMS)

A Java Swing desktop application designed to streamline physical inventory management across warehouse locations, monitor stock thresholds, enforce Role-Based Access Control (RBAC), and maintain detailed system activity logs.

This project is made for the course OOP-2's Project requirement.
---

## Executive Summary & System Architecture Overview

### 1.1 Objective & Scope
The **Storage Management System (SMS)** provides warehouse managers and operators with a centralized desktop interface to:
* Manage physical inventory across granular warehouse locations (**Aisle, Shelf, Bin**).
* Track minimum stock levels with automated low-stock warnings.
* Enforce secure **Role-Based Access Control (RBAC)** for administrative vs. operational actions.
* Log all user operations for auditability and system accountability.

### 1.2 Technology Stack Mapping
* **Language & Runtime:** Java (JDK 8+)
* **GUI Engine:** Java Swing (`JFrame`, `JDialog`, `JTabbedPane`, `JTable`, `JPopupMenu`)
* **Layout Managers:** `BorderLayout`, `FlowLayout`, `GridBagLayout`
* **Data Layer:** MySQL utilizing JDBC with `PreparedStatement` transactions
* **Quality Assurance:** JUnit for automated unit and business logic testing

---

## 2. Complete GUI Window & Screen Architecture

The application operates via a primary window shell (`JFrame`) housing a role-governed `JTabbedPane` with four core modules, an authentication dialog/window (`JFrame`), and a stock adjustment dialog (`JDialog`).

### 2.1 Screen & Window Inventory Summary

| # | Screen / Module ID | Component Type | Access Level | Primary Purpose & Responsibilities |
|---|---|---|---|---|
| **1** | **W1: Login Window** | `JFrame` | Public | Authenticates users and loads the main shell according to role (`ADMIN` vs `OPERATOR`). |
| **2** | **W2: Main Application Shell** | `JFrame` + `JTabbedPane` | Admin & Operator | Top-level window hosting the role-filtered tab container and status message area. |
| **3** | **Tab 1: Inventory & Stock Ops** | `JPanel` (Tab 1) | Admin & Operator | Core stock table, item search, category filters, and quick Check-In / Check-Out triggers. |
| **4** | **Tab 2: Barcode & Location Search** | `JPanel` (Tab 2) | Admin & Operator | Barcode scanning input, item location lookup, and shelf/bin updates. |
| **5** | **Tab 3: Structure & Thresholds** | `JPanel` (Tab 3) | Admin Only | Location (Aisle/Shelf/Bin) setup, category management, and min-stock alert values. |
| **6** | **Tab 4: Users & System Logs** | `JPanel` (Tab 4) | Admin Only | Manage local user accounts and view system action logs. |
| **7** | **D1: Quick Stock Adjustment** | `JDialog` (Modal) | Admin & Operator | Compact popup dialog to enter check-in/check-out quantities. |
| **8** | **P1: Row Context Menu** | `JPopupMenu` | Admin & Operator | Right-click action menu on `JTable` rows for quick edit or stock updates. |

---

## Getting Started

### Prerequisites
* **Java Development Kit (JDK) 24 or newer.** The NetBeans project is set to Java 24 (`javac.source=24`).
* **MySQL Server 8.0 or newer.**
* **NetBeans or IntelliJ IDEA.** The MySQL JDBC driver is already in `lib/`, so you don't need to download it.

### 1. Install and start MySQL

**Windows**
1. Download the **MySQL Installer** from <https://dev.mysql.com/downloads/installer/>, or run `winget install Oracle.MySQL` in PowerShell.
2. During setup, choose a **root password** and keep **"Configure MySQL Server as a Windows Service"** ticked so it starts automatically.
3. To check it's running, open `services.msc` and look for **MySQL80** (or similar) with status *Running*. To start it from an **Administrator** Command Prompt: `net start MySQL80`.
4. The `mysql` command is usually **not** on the PATH. Either use the full path:
   ```bat
   "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p
   ```
   or add `C:\Program Files\MySQL\MySQL Server 8.0\bin` to your PATH. Change the version number to match your install.

**macOS** (Homebrew)
```bash
brew install mysql
brew services start mysql
mysql_secure_installation   # set the root password
```

### 2. Create the database
This **drops and recreates** `storage_db` and fills it with sample data. Run it from the project folder.

**Windows: Command Prompt (cmd)**
```bat
mysql -u root -p < database\schema.sql
```

**Windows: PowerShell** (PowerShell doesn't support `<`)
```powershell
Get-Content database\schema.sql | mysql -u root -p
```

**Windows: MySQL Workbench** (no command line)
Open **File → Open SQL Script…**, choose `database/schema.sql`, then click the ⚡ **Execute** button.

**macOS / Linux**
```bash
mysql -u root -p < database/schema.sql
```

### 3. Add your database login
Copy `db.properties.example` to `db.properties` in the project root folder (next to `build.xml`):

| OS | Command |
|---|---|
| Windows cmd | `copy db.properties.example db.properties` |
| Windows PowerShell | `Copy-Item db.properties.example db.properties` |
| macOS / Linux | `cp db.properties.example db.properties` |

Then open `db.properties` in any text editor (Notepad works) and put in your MySQL password:
```properties
db.url=jdbc:mysql://localhost:3306/storage_db
db.user=root
db.password=YOUR_MYSQL_PASSWORD
```
`db.properties` is git-ignored, so each teammate keeps their own password and it never gets pushed.

### 4. Run the app
Open the project in NetBeans or IntelliJ and run `storagemanagementsystem.StorageManagementSystem`. The app looks for `db.properties` in the folder it runs from, which is the project root when you run it from the IDE.

### Troubleshooting
| Error | Fix |
|---|---|
| `'mysql' is not recognized as an internal or external command` (Windows) | Use the full path to `mysql.exe` or add its `bin` folder to PATH (see step 1). |
| `The '<' operator is reserved for future use` (PowerShell) | Use the `Get-Content … \| mysql …` command from step 2, or use cmd. |
| `Access denied for user 'root'@'localhost'` | Wrong password in `db.properties`, or the file isn't in the project root. |
| `Communications link failure` | MySQL isn't running. Start the service (Windows: `net start MySQL80`, macOS: `brew services start mysql`). |
| `Unknown database 'storage_db'` | Step 2 wasn't run. |

### Test Login Accounts
`database/schema.sql` creates these accounts for trying the app:

| Username | Password | Role | Access |
|---|---|---|---|
| `admin` | `admin123` | ADMIN | All tabs |
| `operator` | `operator123` | OPERATOR | Inventory and Barcode tabs only |

> These are for local testing only. Change them before using real data.

### How to use the app
After logging in, the main window (W2) shows the tabs your role allows, with a status bar at the bottom.

| Tab | Who | What you can do |
|---|---|---|
| **Inventory & Stock Ops** | Admin, Operator | Search by name/barcode, filter by category, **Check In / Check Out** (opens the D1 quantity dialog). Right-click a row for the P1 menu. Admins also get **Add / Edit / Delete Item**. Low stock is shown in orange, out of stock in red. |
| **Barcode & Location Search** | Admin, Operator | Type or scan a barcode and press Enter to see the item card, then choose a location and click **Update Location**. |
| **Structure & Thresholds** | Admin | Add, edit or delete locations and categories (with item counts; double-click a row to edit it), and set an item's minimum stock threshold. |
| **Users & System Logs** | Admin | Create users (ADMIN/OPERATOR), approve accounts registered from the login window, delete users, and view the activity log. |

Every check-in, check-out, reassign and threshold change is saved together with its `activity_logs` row in one transaction (TDD 4.1). Logins, logouts, and item/structure/user changes are logged too.

### Running the tests
JUnit 5 tests are in `test/` and need no database. The JUnit jar is in `lib/`.

* **IntelliJ:** right-click the `test` folder and choose **Run 'All Tests'**.
* **Command line** (from the project folder; on Windows use `;` instead of `:` in classpaths):
  ```bash
  javac -d build/classes -cp lib/mysql-connector-j-26.10.0.jar $(find src -name '*.java')
  javac -d build/test -cp build/classes:lib/junit-platform-console-standalone-1.10.3.jar $(find test -name '*.java')
  java -jar lib/junit-platform-console-standalone-1.10.3.jar execute --class-path build/classes:build/test --scan-class-path
  ```

### Code layout
* `storagemanagementsystem`: Swing windows and tabs
  * `Login` (W1), `RegisterFrame`, `WelcomeSetupFrame` (first-run admin setup)
  * `MainAppFrame` (W2: role-filtered `JTabbedPane` + status bar)
  * `InventoryPanel` (Tab 1, with the P1 right-click menu), `BarcodePanel` (Tab 2), `StructurePanel` (Tab 3), `AdminPanel` (Tab 4)
  * `StockAdjustmentDialog` (D1), `ItemFormDialog` (admin add/edit item), `StructureEditDialog` (admin edit location/category)
  * `Session` (the logged-in user), `UiUtil`, `Refreshable`
* `storagemanagementsystem.model`: one class per table (`User`, `Item`, `Category`, `Location`, `ActivityLog`) and `StockRules` (stock validation and alert status, unit tested)
* `storagemanagementsystem.db`: `Database` (connection), `DatabaseInitializer` (creates and updates tables on startup), `PasswordUtil` (PBKDF2 hashing) and the DAOs: `UserDAO`, `ItemDAO`, `CategoryDAO`, `LocationDAO`, `ActivityLogDAO`
* `test/storagemanagementsystem`: `InventoryTest`, `PasswordUtilTest`

---

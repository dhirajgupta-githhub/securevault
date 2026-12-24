# SecureVault

A desktop app for tracking personal income and spending, built with Java Swing and SQLite.

## Features

- Accounts with salted PBKDF2 password hashing
- Add, edit and delete income and expenses
- Monthly view with income, spending and balance
- Monthly budget, with a red warning when you go over it
- Spending chart by category
- Filter by category and export to CSV

## How it is built

| File | What it does |
| --- | --- |
| `SecureVault.java` | Starts the app and shows the login screen |
| `MainWindow.java` | Main screen, forms, totals and budget |
| `ChartPanel.java` | Draws the spending chart |
| `Database.java` | All database access through JDBC |
| `Passwords.java` | Password hashing |
| `Transaction.java` | One entry, and money handling |
| `CsvExport.java` | CSV export |

- Every query uses a `PreparedStatement`, which prevents SQL injection.
- Money is stored as whole paise, which avoids decimal rounding errors.

The database file itself is not encrypted, so anyone with access to the computer could read the transactions in it.

## Run it on Windows

You need JDK 11 or newer.

```
git clone https://github.com/dhirajgupta-githhub/securevault.git
cd securevault
.\run.bat
```

The first run downloads the SQLite driver.

## Built with

Java, Swing, JDBC and SQLite.

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** All database access. Every query uses a PreparedStatement to prevent SQL injection. */
public class Database implements AutoCloseable {
    private final Connection connection;

    public Database(String file) throws SQLException {
        connection = DriverManager.getConnection("jdbc:sqlite:" + file);
        try (Statement s = connection.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
            s.execute("CREATE TABLE IF NOT EXISTS users ("
                    + "id INTEGER PRIMARY KEY, username TEXT UNIQUE NOT NULL, "
                    + "salt BLOB NOT NULL, password_hash BLOB NOT NULL, "
                    + "budget_paise INTEGER NOT NULL DEFAULT 0)");
            s.execute("CREATE TABLE IF NOT EXISTS transactions ("
                    + "id INTEGER PRIMARY KEY, user_id INTEGER NOT NULL REFERENCES users(id), "
                    + "date TEXT NOT NULL, income INTEGER NOT NULL, category TEXT NOT NULL, "
                    + "note TEXT NOT NULL, paise INTEGER NOT NULL)");
            s.execute("CREATE INDEX IF NOT EXISTS by_user_date ON transactions(user_id, date)");
        }
    }

    /** Creates an account and returns its id, or -1 if the username is taken. */
    public int register(String username, char[] password) throws SQLException {
        byte[] salt = Passwords.newSalt();
        try (PreparedStatement p = connection.prepareStatement(
                "INSERT OR IGNORE INTO users (username, salt, password_hash) VALUES (?, ?, ?)")) {
            p.setString(1, username);
            p.setBytes(2, salt);
            p.setBytes(3, Passwords.hash(password, salt));
            if (p.executeUpdate() == 0) {
                return -1;
            }
        }
        return login(username, password);
    }

    /** Returns the user's id, or -1 if the username or password is wrong. */
    public int login(String username, char[] password) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement(
                "SELECT id, salt, password_hash FROM users WHERE username = ?")) {
            p.setString(1, username);
            try (ResultSet r = p.executeQuery()) {
                if (r.next() && Passwords.matches(password, r.getBytes("salt"),
                        r.getBytes("password_hash"))) {
                    return r.getInt("id");
                }
                return -1;
            }
        }
    }

    public void save(int userId, Transaction t) throws SQLException {
        boolean isNew = t.id == 0;
        String sql = isNew
                ? "INSERT INTO transactions (date, income, category, note, paise, user_id) "
                        + "VALUES (?, ?, ?, ?, ?, ?)"
                : "UPDATE transactions SET date = ?, income = ?, category = ?, note = ?, "
                        + "paise = ? WHERE user_id = ? AND id = ?";
        try (PreparedStatement p = connection.prepareStatement(sql)) {
            p.setString(1, t.date.toString());
            p.setBoolean(2, t.income);
            p.setString(3, t.category);
            p.setString(4, t.note);
            p.setLong(5, t.paise);
            p.setInt(6, userId);
            if (!isNew) {
                p.setInt(7, t.id);
            }
            p.executeUpdate();
        }
    }

    public void delete(int userId, int transactionId) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement(
                "DELETE FROM transactions WHERE user_id = ? AND id = ?")) {
            p.setInt(1, userId);
            p.setInt(2, transactionId);
            p.executeUpdate();
        }
    }

    public List<Transaction> forMonth(int userId, YearMonth month) throws SQLException {
        List<Transaction> result = new ArrayList<>();
        try (PreparedStatement p = connection.prepareStatement(
                "SELECT * FROM transactions WHERE user_id = ? AND date BETWEEN ? AND ? "
                        + "ORDER BY date DESC, id DESC")) {
            p.setInt(1, userId);
            p.setString(2, month.atDay(1).toString());
            p.setString(3, month.atEndOfMonth().toString());
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    result.add(new Transaction(r.getInt("id"),
                            LocalDate.parse(r.getString("date")), r.getBoolean("income"),
                            r.getString("category"), r.getString("note"), r.getLong("paise")));
                }
            }
        }
        return result;
    }

    public long getBudget(int userId) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement(
                "SELECT budget_paise FROM users WHERE id = ?")) {
            p.setInt(1, userId);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getLong(1) : 0;
            }
        }
    }

    public void setBudget(int userId, long paise) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement(
                "UPDATE users SET budget_paise = ? WHERE id = ?")) {
            p.setLong(1, paise);
            p.setInt(2, userId);
            p.executeUpdate();
        }
    }

    @Override
    public void close() throws SQLException {
        connection.close();
    }
}

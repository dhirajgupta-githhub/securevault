import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Starts the app and shows the login screen. */
public class SecureVault extends JFrame {
    private final Database database;
    private final JTextField username = new JTextField();
    private final JPasswordField password = new JPasswordField();

    public SecureVault(Database database) {
        super("SecureVault");
        this.database = database;

        JButton login = new JButton("Log in");
        JButton register = new JButton("Create account");
        login.addActionListener(e -> submit(false));
        register.addActionListener(e -> submit(true));

        JPanel form = new JPanel(new GridLayout(6, 1, 0, 6));
        form.setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));
        form.add(new JLabel("Username"));
        form.add(username);
        form.add(new JLabel("Password (at least 8 characters)"));
        form.add(password);
        form.add(login);
        form.add(register);
        setContentPane(form);
        getRootPane().setDefaultButton(login);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(360, 320);
        setLocationRelativeTo(null);
    }

    private void submit(boolean newAccount) {
        String name = username.getText().trim();
        char[] secret = password.getPassword();
        try {
            if (newAccount && (name.isEmpty() || secret.length < 8)) {
                showError("Enter a username and a password of at least 8 characters.");
                return;
            }
            int userId = newAccount
                    ? database.register(name, secret) : database.login(name, secret);
            if (userId < 0) {
                showError(newAccount ? "That username is already taken."
                        : "Wrong username or password.");
                return;
            }
            new MainWindow(database, userId, name).setVisible(true);
            dispose();
        } catch (SQLException e) {
            showError(e.getMessage());
        } finally {
            Arrays.fill(secret, ' ');
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "SecureVault", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                new SecureVault(new Database("securevault.db")).setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "Could not start: " + e.getMessage(),
                        "SecureVault", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}

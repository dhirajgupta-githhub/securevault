import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/** The main screen: monthly transactions, totals, budget and chart. */
public class MainWindow extends JFrame {
    private static final DateTimeFormatter MONTH =
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    private final Database database;
    private final int userId;
    private YearMonth month = YearMonth.now();
    private List<Transaction> allRows = new ArrayList<>();
    private List<Transaction> shownRows = new ArrayList<>();

    private final JLabel monthLabel = new JLabel("", JLabel.CENTER);
    private final JLabel totalsLabel = new JLabel();
    private final JLabel budgetLabel = new JLabel();
    private final JComboBox<String> filter = new JComboBox<>();
    private final ChartPanel chart = new ChartPanel();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[] {"Date", "Type", "Category", "Note", "Amount"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    public MainWindow(Database database, int userId, String username) {
        super("SecureVault - " + username);
        this.database = database;
        this.userId = userId;

        filter.addItem("All categories");
        for (String category : Transaction.CATEGORIES) {
            filter.addItem(category);
        }
        filter.addActionListener(e -> showRows());
        table.setRowHeight(28);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel months = new JPanel(new FlowLayout(FlowLayout.LEFT));
        monthLabel.setPreferredSize(new java.awt.Dimension(150, 26));
        months.add(button("<", () -> changeMonth(-1)));
        months.add(monthLabel);
        months.add(button(">", () -> changeMonth(1)));
        months.add(filter);

        JPanel summary = new JPanel(new GridLayout(2, 1, 0, 4));
        summary.setBorder(BorderFactory.createEmptyBorder(4, 6, 8, 6));
        summary.add(totalsLabel);
        summary.add(budgetLabel);

        JPanel top = new JPanel(new BorderLayout());
        top.add(months, BorderLayout.NORTH);
        top.add(summary, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(button("Add", () -> edit(null)));
        buttons.add(button("Edit", () -> withSelected(this::edit)));
        buttons.add(button("Delete", () -> withSelected(this::delete)));
        buttons.add(button("Set budget", this::changeBudget));
        buttons.add(button("Export CSV", this::export));

        JPanel content = new JPanel(new BorderLayout(10, 6));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(top, BorderLayout.NORTH);
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(chart, BorderLayout.EAST);
        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(960, 560);
        setLocationRelativeTo(null);
        refresh();
    }

    private JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(e -> action.run());
        return button;
    }

    private void changeMonth(int change) {
        month = month.plusMonths(change);
        refresh();
    }

    private void refresh() {
        try {
            allRows = database.forMonth(userId, month);
            long income = 0;
            long spent = 0;
            Map<String, Long> byCategory = new HashMap<>();
            for (Transaction t : allRows) {
                if (t.income) {
                    income += t.paise;
                } else {
                    spent += t.paise;
                    byCategory.merge(t.category, t.paise, Long::sum);
                }
            }
            monthLabel.setText(month.format(MONTH));
            totalsLabel.setText("Income " + Transaction.formatRupees(income)
                    + "     Spent " + Transaction.formatRupees(spent)
                    + "     Balance " + (income < spent ? "-" : "")
                    + Transaction.formatRupees(Math.abs(income - spent)));
            showBudget(database.getBudget(userId), spent);
            chart.show(byCategory);
            showRows();
        } catch (SQLException e) {
            showError(e.getMessage());
        }
    }

    private void showBudget(long budget, long spent) {
        boolean over = budget > 0 && spent > budget;
        budgetLabel.setForeground(over ? new Color(0xB3402E) : new Color(0x1D6B5C));
        if (budget == 0) {
            budgetLabel.setText("No monthly budget set.");
        } else if (over) {
            budgetLabel.setText("Over budget by " + Transaction.formatRupees(spent - budget));
        } else {
            budgetLabel.setText(Transaction.formatRupees(budget - spent) + " left of your "
                    + Transaction.formatRupees(budget) + " budget");
        }
    }

    private void showRows() {
        shownRows = new ArrayList<>();
        tableModel.setRowCount(0);
        for (Transaction t : allRows) {
            if (filter.getSelectedIndex() == 0 || t.category.equals(filter.getSelectedItem())) {
                shownRows.add(t);
                tableModel.addRow(new Object[] {t.date, t.income ? "Income" : "Expense",
                    t.category, t.note, Transaction.formatRupees(t.paise)});
            }
        }
    }

    private void withSelected(java.util.function.Consumer<Transaction> action) {
        int row = table.getSelectedRow();
        if (row < 0) {
            showError("Click a transaction in the table first.");
        } else {
            action.accept(shownRows.get(row));
        }
    }

    /** Opens the form. Pass null to add a new transaction. */
    private void edit(Transaction old) {
        LocalDate firstDate = month.equals(YearMonth.now()) ? LocalDate.now() : month.atDay(1);
        JComboBox<String> type = new JComboBox<>(new String[] {"Expense", "Income"});
        JComboBox<String> category = new JComboBox<>(Transaction.CATEGORIES);
        JTextField amount = new JTextField();
        JTextField date = new JTextField(firstDate.toString());
        JTextField note = new JTextField();
        if (old != null) {
            type.setSelectedItem(old.income ? "Income" : "Expense");
            category.setSelectedItem(old.category);
            amount.setText(java.math.BigDecimal.valueOf(old.paise, 2).toPlainString());
            date.setText(old.date.toString());
            note.setText(old.note);
        }
        JComponent[] form = {new JLabel("Type"), type, new JLabel("Category"), category,
            new JLabel("Amount in rupees"), amount, new JLabel("Date (YYYY-MM-DD)"), date,
            new JLabel("Note"), note};

        while (JOptionPane.showConfirmDialog(this, form,
                old == null ? "Add transaction" : "Edit transaction",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
                == JOptionPane.OK_OPTION) {
            try {
                Transaction t = new Transaction(old == null ? 0 : old.id,
                        LocalDate.parse(date.getText().trim()), type.getSelectedIndex() == 1,
                        (String) category.getSelectedItem(), note.getText().trim(),
                        Transaction.parseRupees(amount.getText()));
                database.save(userId, t);
                month = YearMonth.from(t.date);
                refresh();
                return;
            } catch (DateTimeParseException e) {
                showError("Enter the date like 2026-12-24.");
            } catch (IllegalArgumentException | SQLException e) {
                showError(e.getMessage());
            }
        }
    }

    private void delete(Transaction t) {
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete this " + Transaction.formatRupees(t.paise) + " transaction?",
                "Delete", JOptionPane.OK_CANCEL_OPTION);
        if (answer == JOptionPane.OK_OPTION) {
            try {
                database.delete(userId, t.id);
                refresh();
            } catch (SQLException e) {
                showError(e.getMessage());
            }
        }
    }

    private void changeBudget() {
        String text = JOptionPane.showInputDialog(this, "Monthly budget in rupees:");
        if (text == null) {
            return;
        }
        try {
            database.setBudget(userId, Transaction.parseRupees(text));
            refresh();
        } catch (IllegalArgumentException | SQLException e) {
            showError(e.getMessage());
        }
    }

    private void export() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("securevault-" + month + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (file.exists() && JOptionPane.showConfirmDialog(this,
                file.getName() + " already exists. Replace it?", "Export CSV",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            CsvExport.write(shownRows, file);
            JOptionPane.showMessageDialog(this, "Saved " + file.getName());
        } catch (IOException e) {
            showError("Could not save the file: " + e.getMessage());
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "SecureVault", JOptionPane.ERROR_MESSAGE);
    }
}

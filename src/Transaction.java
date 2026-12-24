import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** One income or expense entry. Money is stored in paise to avoid rounding errors. */
public class Transaction {
    public static final String[] CATEGORIES = {
        "Food", "Rent", "Travel", "Shopping", "Bills", "Health", "Salary", "Other"
    };

    public final int id;
    public final LocalDate date;
    public final boolean income;
    public final String category;
    public final String note;
    public final long paise;

    public Transaction(int id, LocalDate date, boolean income, String category,
                       String note, long paise) {
        this.id = id;
        this.date = date;
        this.income = income;
        this.category = category;
        this.note = note;
        this.paise = paise;
    }

    /** Turns text such as "1,250.50" into paise. Throws IllegalArgumentException if invalid. */
    public static long parseRupees(String text) {
        BigDecimal amount;
        try {
            amount = new BigDecimal(text.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter the amount as a number, like 250 or 99.50.");
        }
        if (amount.signum() <= 0 || amount.compareTo(new BigDecimal("1000000000")) > 0) {
            throw new IllegalArgumentException("Enter an amount between 0.01 and 1,000,000,000.");
        }
        try {
            return amount.movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact();
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Use at most two decimal places.");
        }
    }

    public static String formatRupees(long paise) {
        return String.format("\u20B9%,.2f", BigDecimal.valueOf(paise, 2));
    }
}

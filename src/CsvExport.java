import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/** Saves transactions as a CSV file that opens in Excel. */
public class CsvExport {
    public static void write(List<Transaction> transactions, File file) throws IOException {
        // The first character tells Excel that the file is UTF-8
        StringBuilder csv = new StringBuilder("\uFEFFDate,Type,Category,Note,Amount\r\n");
        for (Transaction t : transactions) {
            csv.append(t.date).append(',')
                    .append(t.income ? "Income" : "Expense").append(',')
                    .append(t.category).append(',')
                    .append(quote(t.note)).append(',')
                    .append(BigDecimal.valueOf(t.paise, 2).toPlainString()).append("\r\n");
        }
        Files.write(file.toPath(), csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static String quote(String text) {
        // A leading apostrophe stops Excel from running a note as a formula
        if (!text.isEmpty() && "=+-@".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        return '"' + text.replace("\"", "\"\"") + '"';
    }
}

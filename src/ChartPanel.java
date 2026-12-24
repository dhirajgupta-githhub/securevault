import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.JPanel;

/** Draws one horizontal bar per spending category, largest first. */
public class ChartPanel extends JPanel {
    private List<Map.Entry<String, Long>> bars = new ArrayList<>();

    public ChartPanel() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(330, 300));
    }

    public void show(Map<String, Long> totals) {
        bars = new ArrayList<>(totals.entrySet());
        bars.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x10332F));
        g.setFont(getFont().deriveFont(java.awt.Font.BOLD, 15f));
        g.drawString("Spending by category", 16, 28);
        g.setFont(getFont().deriveFont(13f));
        if (bars.isEmpty()) {
            g.drawString("No spending this month.", 16, 58);
            return;
        }
        long largest = bars.get(0).getValue();
        int y = 58;
        for (Map.Entry<String, Long> bar : bars) {
            String amount = Transaction.formatRupees(bar.getValue());
            g.setColor(new Color(0x10332F));
            g.drawString(bar.getKey(), 16, y);
            g.drawString(amount, getWidth() - 16 - g.getFontMetrics().stringWidth(amount), y);
            g.setColor(new Color(0x1D6B5C));
            int width = (int) ((getWidth() - 32) * (double) bar.getValue() / largest);
            g.fillRect(16, y + 6, Math.max(2, width), 10);
            y += 40;
        }
    }
}

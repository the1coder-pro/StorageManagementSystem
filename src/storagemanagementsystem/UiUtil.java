package storagemanagementsystem;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import storagemanagementsystem.model.StockRules;

/** Small helpers shared by the tabs and dialogs. */
public final class UiUtil {

    public static final Color OK_COLOR = new Color(0, 128, 0);
    public static final Color LOW_COLOR = new Color(204, 102, 0);
    public static final Color OUT_COLOR = new Color(190, 0, 0);

    private UiUtil() {
    }

    /** A table model whose cells can't be edited by double-clicking. */
    public static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    /** Colour for an alert status text (OK / LOW STOCK / OUT OF STOCK). */
    public static Color alertColor(String status) {
        if (StockRules.STATUS_OUT.equals(status)) {
            return OUT_COLOR;
        }
        if (StockRules.STATUS_LOW.equals(status)) {
            return LOW_COLOR;
        }
        return OK_COLOR;
    }

    /** Renders the Alert Status column in bold green / orange / red. */
    public static class AlertStatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            c.setFont(c.getFont().deriveFont(Font.BOLD));
            if (!isSelected) {
                c.setForeground(alertColor(String.valueOf(value)));
            }
            return c;
        }
    }

    /** Turns common database errors into a message a user can act on. */
    public static String describe(SQLException ex) {
        if (ex instanceof SQLIntegrityConstraintViolationException) {
            String msg = String.valueOf(ex.getMessage());
            if (msg.contains("Duplicate")) {
                return "That value already exists. Please choose a different one.";
            }
            if (msg.contains("foreign key")) {
                return "It is still in use by one or more items. Move or delete those items first.";
            }
        }
        return ex.getMessage();
    }

    public static void showDbError(Component parent, SQLException ex) {
        JOptionPane.showMessageDialog(parent, "Database error:\n" + describe(ex), "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void showWarning(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Check your input", JOptionPane.WARNING_MESSAGE);
    }

    /** GridBag constraints for one cell of a form. */
    public static GridBagConstraints cell(int x, int y) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x;
        c.gridy = y;
        c.insets = new Insets(5, 6, 5, 6);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        return c;
    }
}

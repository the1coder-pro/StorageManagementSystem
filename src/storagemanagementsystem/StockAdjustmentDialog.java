package storagemanagementsystem;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import storagemanagementsystem.db.Database;
import storagemanagementsystem.db.ItemDAO;
import storagemanagementsystem.model.Item;
import storagemanagementsystem.model.StockRules;

/**
 * D1: Quick Stock Adjustment. A small modal dialog to enter a check-in or check-out quantity.
 * The stock change and its activity log row are saved in one transaction by ItemDAO.
 */
public class StockAdjustmentDialog extends JDialog {

    public enum Mode { CHECK_IN, CHECK_OUT }

    private static final int MAX_CHECK_IN = 1_000_000;

    private final Item item;
    private final Mode mode;
    private final String username;
    private final JSpinner amountSpinner;
    private int savedAmount = 0;

    public StockAdjustmentDialog(Window owner, Item item, Mode mode, String username) {
        super(owner, mode == Mode.CHECK_IN ? "Check In Stock" : "Check Out Stock", ModalityType.APPLICATION_MODAL);
        this.item = item;
        this.mode = mode;
        this.username = username;
        int max = mode == Mode.CHECK_IN ? MAX_CHECK_IN : Math.max(1, item.quantity());
        amountSpinner = new JSpinner(new SpinnerNumberModel(1, 1, max, 1));

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 4, 12));
        JLabel title = new JLabel(item.name());
        title.setFont(title.getFont().deriveFont(Font.BOLD, 15f));
        GridBagConstraints c = UiUtil.cell(0, 0);
        c.gridwidth = 2;
        form.add(title, c);
        addRow(form, 1, "Barcode:", new JLabel(item.barcode()));
        addRow(form, 2, "Location:", new JLabel(item.locationCode()));
        addRow(form, 3, "Current stock:", new JLabel(item.quantity() + " pcs"));
        addRow(form, 4, mode == Mode.CHECK_IN ? "Quantity to add:" : "Quantity to remove:", amountSpinner);

        JButton okBtn = new JButton(mode == Mode.CHECK_IN ? "Check In" : "Check Out");
        JButton cancelBtn = new JButton("Cancel");
        okBtn.addActionListener(e -> save());
        cancelBtn.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(okBtn);
        buttons.add(cancelBtn);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(okBtn);
        pack();
        setLocationRelativeTo(owner);
    }

    /** Opens the dialog and waits. @return the amount checked in/out, or 0 if cancelled. */
    public int showDialog() {
        setVisible(true);
        return savedAmount;
    }

    private void addRow(JPanel form, int row, String label, JComponent field) {
        form.add(new JLabel(label), UiUtil.cell(0, row));
        form.add(field, UiUtil.cell(1, row));
    }

    private void save() {
        try {
            amountSpinner.commitEdit();
        } catch (java.text.ParseException e) {
            UiUtil.showWarning(this, "Please enter a whole number.");
            return;
        }
        int amount = (Integer) amountSpinner.getValue();
        if (!StockRules.isValidAmount(amount)) {
            UiUtil.showWarning(this, "Quantity must be greater than 0.");
            return;
        }
        if (mode == Mode.CHECK_OUT && !StockRules.canCheckOut(item.quantity(), amount)) {
            UiUtil.showWarning(this, "Not enough stock. Only " + item.quantity() + " pcs available.");
            return;
        }
        try {
            ItemDAO dao = new ItemDAO(Database.getConnection());
            boolean ok = mode == Mode.CHECK_IN
                    ? dao.checkIn(item.id(), amount, username)
                    : dao.checkOut(item.id(), amount, username);
            if (!ok) {
                UiUtil.showWarning(this, "Stock changed since the list was loaded and there is not enough left.\n"
                        + "Refresh the list and try again.");
                return;
            }
            savedAmount = amount;
            dispose();
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }
}

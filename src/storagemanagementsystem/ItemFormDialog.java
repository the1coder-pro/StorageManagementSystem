package storagemanagementsystem;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;
import storagemanagementsystem.db.ActivityLogDAO;
import storagemanagementsystem.db.CategoryDAO;
import storagemanagementsystem.db.Database;
import storagemanagementsystem.db.ItemDAO;
import storagemanagementsystem.db.LocationDAO;
import storagemanagementsystem.model.Category;
import storagemanagementsystem.model.Item;
import storagemanagementsystem.model.Location;

/**
 * Admin-only form to add a new item or edit an existing one (Tab 1 "Full Access (CRUD)").
 * Quantity is set only when adding; after that it changes through Check In / Check Out.
 * Location is set when adding; after that it changes through Tab 2 "Update Location".
 */
public class ItemFormDialog extends JDialog {

    private final Item existing;
    private final String username;
    private final JTextField barcodeField = new JTextField(18);
    private final JTextField nameField = new JTextField(18);
    private final JComboBox<Category> categoryBox = new JComboBox<>();
    private final JComboBox<Location> locationBox = new JComboBox<>();
    private final JSpinner quantitySpinner = new JSpinner(new SpinnerNumberModel(0, 0, 1_000_000, 1));
    private final JSpinner thresholdSpinner = new JSpinner(new SpinnerNumberModel(5, 0, 1_000_000, 1));
    private boolean saved = false;

    /** @param existing the item to edit, or null to add a new one. */
    public ItemFormDialog(Window owner, Item existing, String username) {
        super(owner, existing == null ? "Add Item" : "Edit Item", ModalityType.APPLICATION_MODAL);
        this.existing = existing;
        this.username = username;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        int row = 0;
        addRow(form, row++, "Barcode:", barcodeField);
        addRow(form, row++, "Item name:", nameField);
        addRow(form, row++, "Category:", categoryBox);
        if (existing == null) {
            addRow(form, row++, "Location:", locationBox);
            addRow(form, row++, "Starting quantity:", quantitySpinner);
        }
        addRow(form, row, "Min threshold:", thresholdSpinner);

        JButton saveBtn = new JButton("Save");
        JButton cancelBtn = new JButton("Cancel");
        saveBtn.addActionListener(e -> save());
        cancelBtn.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(saveBtn);
        buttons.add(cancelBtn);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(saveBtn);

        loadChoices();
        if (existing != null) {
            barcodeField.setText(existing.barcode());
            nameField.setText(existing.name());
            thresholdSpinner.setValue(existing.minThreshold());
        }
        pack();
        setLocationRelativeTo(owner);
    }

    /** Opens the dialog and waits. @return true if the item was saved. */
    public boolean showDialog() {
        setVisible(true);
        return saved;
    }

    private void addRow(JPanel form, int row, String label, JComponent field) {
        form.add(new JLabel(label), UiUtil.cell(0, row));
        form.add(field, UiUtil.cell(1, row));
    }

    private void loadChoices() {
        try {
            List<Category> categories = new CategoryDAO(Database.getConnection()).findAll();
            for (Category cat : categories) {
                categoryBox.addItem(cat);
                if (existing != null && cat.id() == existing.categoryId()) {
                    categoryBox.setSelectedItem(cat);
                }
            }
            for (Location loc : new LocationDAO(Database.getConnection()).findAll()) {
                locationBox.addItem(loc);
            }
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void save() {
        String barcode = barcodeField.getText().trim();
        String name = nameField.getText().trim();
        Category category = (Category) categoryBox.getSelectedItem();
        Location location = (Location) locationBox.getSelectedItem();
        int threshold = (Integer) thresholdSpinner.getValue();

        if (barcode.isEmpty() || name.isEmpty()) {
            UiUtil.showWarning(this, "Barcode and item name are required.");
            return;
        }
        if (category == null) {
            UiUtil.showWarning(this, "Add a category in the Structure & Thresholds tab first.");
            return;
        }
        if (existing == null && location == null) {
            UiUtil.showWarning(this, "Add a location in the Structure & Thresholds tab first.");
            return;
        }
        try {
            ItemDAO dao = new ItemDAO(Database.getConnection());
            ActivityLogDAO log = new ActivityLogDAO(Database.getConnection());
            if (existing == null) {
                int quantity = (Integer) quantitySpinner.getValue();
                int id = dao.add(barcode, name, category.id(), location.id(), quantity, threshold);
                log.log(username, ActivityLogDAO.ADD_ITEM,
                        "Added item " + id + " '" + name + "' (" + barcode + ") with " + quantity + " units.");
            } else {
                dao.update(existing.id(), barcode, name, category.id(), threshold);
                log.log(username, ActivityLogDAO.EDIT_ITEM, "Edited item " + existing.id() + " '" + name + "'.");
            }
            saved = true;
            dispose();
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }
}

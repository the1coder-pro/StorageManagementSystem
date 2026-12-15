package storagemanagementsystem;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import storagemanagementsystem.db.ActivityLogDAO;
import storagemanagementsystem.db.CategoryDAO;
import storagemanagementsystem.db.Database;
import storagemanagementsystem.db.LocationDAO;
import storagemanagementsystem.model.Category;
import storagemanagementsystem.model.Location;

/**
 * Admin-only form to edit a location (code and description) or rename a category (Tab 3).
 * Items stay linked, because they refer to the location or category by its id.
 */
public class StructureEditDialog extends JDialog {

    private static final int MAX_LOCATION_CODE = 50;
    private static final int MAX_DESCRIPTION = 100;
    private static final int MAX_CATEGORY_NAME = 100;

    // Exactly one of these two is set: the thing being edited
    private final Location location;
    private final Category category;
    private final String username;

    private final JTextField nameField = new JTextField(22);
    private final JTextField descriptionField = new JTextField(22);
    private final JButton saveBtn = new JButton("Save");
    private final JButton cancelBtn = new JButton("Cancel");
    private boolean saved = false;

    public StructureEditDialog(Window owner, Location location, String username) {
        this(owner, "Edit Location", location, null, username);
    }

    public StructureEditDialog(Window owner, Category category, String username) {
        this(owner, "Edit Category", null, category, username);
    }

    private StructureEditDialog(Window owner, String title, Location location, Category category, String username) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        this.location = location;
        this.category = category;
        this.username = username;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 4, 12));
        if (location != null) {
            addRow(form, 0, "Location code:", nameField);
            addRow(form, 1, "Description:", descriptionField);
            nameField.setText(location.code());
            descriptionField.setText(location.description());
            nameField.setToolTipText("e.g. Aisle1-ShelfB-Bin3");
        } else {
            addRow(form, 0, "Category name:", nameField);
            nameField.setText(category.name());
        }
        nameField.selectAll();

        saveBtn.addActionListener(e -> save());
        cancelBtn.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(saveBtn);
        buttons.add(cancelBtn);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(saveBtn); // Enter saves
        pack();
        setLocationRelativeTo(owner);
    }

    /** Opens the dialog and waits. @return true if a change was saved. */
    public boolean showDialog() {
        setVisible(true);
        return saved;
    }

    private void addRow(JPanel form, int row, String label, JComponent field) {
        form.add(new JLabel(label), UiUtil.cell(0, row));
        form.add(field, UiUtil.cell(1, row));
    }

    private void save() {
        try {
            saved = location != null ? saveLocation() : saveCategory();
            if (saved) {
                dispose();
            }
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex); // e.g. the new name is already used
        }
    }

    private boolean saveLocation() throws SQLException {
        String code = nameField.getText().trim();
        String description = descriptionField.getText().trim();
        if (code.isEmpty()) {
            UiUtil.showWarning(this, "Enter a location code, e.g. Aisle1-ShelfB-Bin3.");
            return false;
        }
        if (code.length() > MAX_LOCATION_CODE || description.length() > MAX_DESCRIPTION) {
            UiUtil.showWarning(this, "Location code must be at most " + MAX_LOCATION_CODE
                    + " characters and description at most " + MAX_DESCRIPTION + ".");
            return false;
        }
        boolean ok = new LocationDAO(Database.getConnection())
                .update(location.id(), code, description.isEmpty() ? null : description);
        if (!ok) {
            UiUtil.showWarning(this, "The location no longer exists. It may have been deleted.");
            return false;
        }
        String details = code.equals(location.code())
                ? "Edited location " + code + "."
                : "Renamed location " + location.code() + " to " + code + ".";
        log(ActivityLogDAO.EDIT_LOCATION, details);
        return true;
    }

    private boolean saveCategory() throws SQLException {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            UiUtil.showWarning(this, "Enter a category name.");
            return false;
        }
        if (name.length() > MAX_CATEGORY_NAME) {
            UiUtil.showWarning(this, "Category name must be at most " + MAX_CATEGORY_NAME + " characters.");
            return false;
        }
        if (!new CategoryDAO(Database.getConnection()).update(category.id(), name)) {
            UiUtil.showWarning(this, "The category no longer exists. It may have been deleted.");
            return false;
        }
        log(ActivityLogDAO.EDIT_CATEGORY, "Renamed category " + category.name() + " to " + name + ".");
        return true;
    }

    private void log(String action, String details) throws SQLException {
        new ActivityLogDAO(Database.getConnection()).log(username, action, details);
    }
}

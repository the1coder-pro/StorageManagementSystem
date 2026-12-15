package storagemanagementsystem;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import storagemanagementsystem.db.ActivityLogDAO;
import storagemanagementsystem.db.CategoryDAO;
import storagemanagementsystem.db.Database;
import storagemanagementsystem.db.ItemDAO;
import storagemanagementsystem.db.LocationDAO;
import storagemanagementsystem.model.Category;
import storagemanagementsystem.model.Item;
import storagemanagementsystem.model.Location;
import storagemanagementsystem.model.StockRules;

/**
 * Tab 3: Structure, Categories & Thresholds (Admin only).
 * Left: locations and categories with item counts. Right: forms to add/edit/delete them and to set
 * an item's minimum stock threshold.
 */
public class StructurePanel extends JPanel implements Refreshable {

    private final MainAppFrame app;

    private final DefaultTableModel locationModel = UiUtil.readOnlyModel("Location Code", "Description", "Items");
    private final JTable locationTable = new JTable(locationModel);
    private final List<Location> shownLocations = new ArrayList<>();

    private final DefaultTableModel categoryModel = UiUtil.readOnlyModel("Item Categories", "Count");
    private final JTable categoryTable = new JTable(categoryModel);
    private final List<Category> shownCategories = new ArrayList<>();

    private final JTextField nameField = new JTextField(20);
    private final JTextField descriptionField = new JTextField(20);
    private final JButton addLocationBtn = new JButton("Add Location");
    private final JButton addCategoryBtn = new JButton("Add Category");
    private final JButton editLocationBtn = new JButton("Edit Selected Location");
    private final JButton editCategoryBtn = new JButton("Edit Selected Category");
    private final JButton deleteLocationBtn = new JButton("Delete Selected Location");
    private final JButton deleteCategoryBtn = new JButton("Delete Selected Category");

    private final JComboBox<Item> itemBox = new JComboBox<>();
    private final JTextField thresholdField = new JTextField(6);
    private final JButton saveThresholdBtn = new JButton("Save Threshold");
    private final DefaultTableModel detailModel = UiUtil.readOnlyModel("Field", "Value");
    private boolean loadingItems = false;

    public StructurePanel(MainAppFrame app) {
        this.app = app;
        setLayout(new BorderLayout());

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildLists(), buildForms());
        split.setResizeWeight(0.5);
        split.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        add(split, BorderLayout.CENTER);

        addLocationBtn.addActionListener(e -> addLocation());
        addCategoryBtn.addActionListener(e -> addCategory());
        editLocationBtn.addActionListener(e -> editLocation());
        editCategoryBtn.addActionListener(e -> editCategory());
        onDoubleClick(locationTable, this::editLocation);
        onDoubleClick(categoryTable, this::editCategory);
        deleteLocationBtn.addActionListener(e -> deleteLocation());
        deleteCategoryBtn.addActionListener(e -> deleteCategory());
        saveThresholdBtn.addActionListener(e -> saveThreshold());
        thresholdField.addActionListener(e -> saveThreshold());
        itemBox.addActionListener(e -> {
            if (!loadingItems) {
                showItemDetails();
            }
        });

        refreshData();
    }

    private JComponent buildLists() {
        locationTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        categoryTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        locationTable.getColumnModel().getColumn(2).setMaxWidth(60);
        categoryTable.getColumnModel().getColumn(1).setMaxWidth(60);

        JScrollPane locScroll = new JScrollPane(locationTable);
        locScroll.setBorder(BorderFactory.createTitledBorder("Locations (Aisle / Shelf / Bin)"));
        JScrollPane catScroll = new JScrollPane(categoryTable);
        catScroll.setBorder(BorderFactory.createTitledBorder("Item Categories"));

        JPanel left = new JPanel(new GridLayout(2, 1, 0, 8));
        left.add(locScroll);
        left.add(catScroll);
        return left;
    }

    private JComponent buildForms() {
        // Locations & categories form
        JPanel structureForm = new JPanel(new GridBagLayout());
        structureForm.setBorder(BorderFactory.createTitledBorder("Locations & Categories"));
        structureForm.add(new JLabel("Location or category name:"), UiUtil.cell(0, 0));
        structureForm.add(nameField, UiUtil.cell(1, 0));
        structureForm.add(new JLabel("Description (locations only):"), UiUtil.cell(0, 1));
        structureForm.add(descriptionField, UiUtil.cell(1, 1));
        nameField.setToolTipText("e.g. Aisle1-ShelfB-Bin3 for a location, or Electronics for a category");

        JPanel addButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        addButtons.add(addLocationBtn);
        addButtons.add(addCategoryBtn);
        GridBagConstraints c = UiUtil.cell(0, 2);
        c.gridwidth = 2;
        structureForm.add(addButtons, c);

        JPanel editButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        editButtons.add(editLocationBtn);
        editButtons.add(editCategoryBtn);
        c = UiUtil.cell(0, 3);
        c.gridwidth = 2;
        structureForm.add(editButtons, c);

        JPanel deleteButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        deleteButtons.add(deleteLocationBtn);
        deleteButtons.add(deleteCategoryBtn);
        c = UiUtil.cell(0, 4);
        c.gridwidth = 2;
        structureForm.add(deleteButtons, c);

        // Threshold form
        JPanel thresholdForm = new JPanel(new GridBagLayout());
        thresholdForm.setBorder(BorderFactory.createTitledBorder("Min Stock Threshold"));
        thresholdForm.add(new JLabel("Item:"), UiUtil.cell(0, 0));
        c = UiUtil.cell(1, 0);
        c.weightx = 1;
        thresholdForm.add(itemBox, c);
        thresholdForm.add(new JLabel("Min stock threshold:"), UiUtil.cell(0, 1));
        JPanel thresholdRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        thresholdRow.add(thresholdField);
        thresholdRow.add(saveThresholdBtn);
        thresholdForm.add(thresholdRow, UiUtil.cell(1, 1));

        JTable detailTable = new JTable(detailModel);
        detailTable.setFocusable(false);
        detailTable.setRowSelectionAllowed(false);
        JScrollPane detailScroll = new JScrollPane(detailTable);
        detailScroll.setPreferredSize(new Dimension(300, 110));
        c = UiUtil.cell(0, 2);
        c.gridwidth = 2;
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        thresholdForm.add(detailScroll, c);

        JPanel right = new JPanel(new BorderLayout(0, 8));
        right.add(structureForm, BorderLayout.NORTH);
        right.add(thresholdForm, BorderLayout.CENTER);
        return right;
    }

    @Override
    public void refreshData() {
        loadLocations();
        loadCategories();
        loadItems();
    }

    // ----- Loading -----

    private void loadLocations() {
        try {
            Map<Location, Integer> counts = new LocationDAO(Database.getConnection()).itemCounts();
            shownLocations.clear();
            locationModel.setRowCount(0);
            counts.forEach((loc, count) -> {
                shownLocations.add(loc);
                locationModel.addRow(new Object[]{loc.code(), loc.description(), count});
            });
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void loadCategories() {
        try {
            Map<Category, Integer> counts = new CategoryDAO(Database.getConnection()).itemCounts();
            shownCategories.clear();
            categoryModel.setRowCount(0);
            counts.forEach((cat, count) -> {
                shownCategories.add(cat);
                categoryModel.addRow(new Object[]{cat.name(), count});
            });
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void loadItems() {
        Item selected = (Item) itemBox.getSelectedItem();
        loadingItems = true;
        try {
            itemBox.removeAllItems();
            for (Item it : new ItemDAO(Database.getConnection()).findAll()) {
                itemBox.addItem(it);
                if (selected != null && it.id() == selected.id()) {
                    itemBox.setSelectedItem(it);
                }
            }
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        } finally {
            loadingItems = false;
        }
        showItemDetails();
    }

    private void showItemDetails() {
        Item item = (Item) itemBox.getSelectedItem();
        detailModel.setRowCount(0);
        if (item == null) {
            thresholdField.setText("");
            return;
        }
        thresholdField.setText(String.valueOf(item.minThreshold()));
        detailModel.addRow(new Object[]{"Name", item.name()});
        detailModel.addRow(new Object[]{"Location", item.locationCode()});
        detailModel.addRow(new Object[]{"Quantity", item.quantity()});
        detailModel.addRow(new Object[]{"Min stock threshold", item.minThreshold()});
        detailModel.addRow(new Object[]{"Alert status", item.alertStatus()});
    }

    // ----- Actions -----

    private void addLocation() {
        String code = nameField.getText().trim();
        String description = descriptionField.getText().trim();
        if (code.isEmpty()) {
            UiUtil.showWarning(this, "Enter a location code, e.g. Aisle1-ShelfB-Bin3.");
            return;
        }
        if (code.length() > 50 || description.length() > 100) {
            UiUtil.showWarning(this, "Location code must be at most 50 characters and description at most 100.");
            return;
        }
        try {
            new LocationDAO(Database.getConnection()).add(code, description.isEmpty() ? null : description);
            log(ActivityLogDAO.ADD_LOCATION, "Added location " + code + ".");
            nameField.setText("");
            descriptionField.setText("");
            loadLocations();
            app.setStatus("Location " + code + " added.");
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void addCategory() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            UiUtil.showWarning(this, "Enter a category name.");
            return;
        }
        if (name.length() > 100) {
            UiUtil.showWarning(this, "Category name must be at most 100 characters.");
            return;
        }
        try {
            new CategoryDAO(Database.getConnection()).add(name);
            log(ActivityLogDAO.ADD_CATEGORY, "Added category " + name + ".");
            nameField.setText("");
            loadCategories();
            app.setStatus("Category " + name + " added.");
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void editLocation() {
        int row = locationTable.getSelectedRow();
        if (row < 0) {
            UiUtil.showWarning(this, "Select a location in the list first.");
            return;
        }
        Location loc = shownLocations.get(row);
        if (new StructureEditDialog(SwingUtilities.getWindowAncestor(this), loc, app.getUser().username()).showDialog()) {
            refreshData(); // the threshold form shows the item's location too
            app.setStatus("Location " + loc.code() + " updated.");
        }
    }

    private void editCategory() {
        int row = categoryTable.getSelectedRow();
        if (row < 0) {
            UiUtil.showWarning(this, "Select a category in the list first.");
            return;
        }
        Category cat = shownCategories.get(row);
        if (new StructureEditDialog(SwingUtilities.getWindowAncestor(this), cat, app.getUser().username()).showDialog()) {
            refreshData();
            app.setStatus("Category " + cat.name() + " updated.");
        }
    }

    private static void onDoubleClick(JTable table, Runnable action) {
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e) && table.rowAtPoint(e.getPoint()) >= 0) {
                    action.run();
                }
            }
        });
    }

    private void deleteLocation() {
        int row = locationTable.getSelectedRow();
        if (row < 0) {
            UiUtil.showWarning(this, "Select a location in the list first.");
            return;
        }
        Location loc = shownLocations.get(row);
        if (!confirm("Delete location " + loc.code() + "?")) {
            return;
        }
        try {
            new LocationDAO(Database.getConnection()).delete(loc.id());
            log(ActivityLogDAO.DELETE_LOCATION, "Deleted location " + loc.code() + ".");
            loadLocations();
            app.setStatus("Location " + loc.code() + " deleted.");
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void deleteCategory() {
        int row = categoryTable.getSelectedRow();
        if (row < 0) {
            UiUtil.showWarning(this, "Select a category in the list first.");
            return;
        }
        Category cat = shownCategories.get(row);
        if (!confirm("Delete category " + cat.name() + "?")) {
            return;
        }
        try {
            new CategoryDAO(Database.getConnection()).delete(cat.id());
            log(ActivityLogDAO.DELETE_CATEGORY, "Deleted category " + cat.name() + ".");
            loadCategories();
            app.setStatus("Category " + cat.name() + " deleted.");
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void saveThreshold() {
        Item item = (Item) itemBox.getSelectedItem();
        if (item == null) {
            UiUtil.showWarning(this, "Choose an item first.");
            return;
        }
        Integer threshold = StockRules.parseWholeNumber(thresholdField.getText());
        if (threshold == null || !StockRules.isValidThreshold(threshold)) {
            UiUtil.showWarning(this, "Min stock threshold must be a whole number of 0 or more.");
            return;
        }
        try {
            boolean ok = new ItemDAO(Database.getConnection())
                    .updateMinThreshold(item.id(), threshold, app.getUser().username());
            if (!ok) {
                UiUtil.showWarning(this, "The item no longer exists. It may have been deleted.");
            } else {
                app.setStatus("Min threshold of '" + item.name() + "' set to " + threshold + ".");
            }
            loadItems();
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this, message, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void log(String action, String details) throws SQLException {
        new ActivityLogDAO(Database.getConnection()).log(app.getUser().username(), action, details);
    }
}

package storagemanagementsystem;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import storagemanagementsystem.db.ActivityLogDAO;
import storagemanagementsystem.db.CategoryDAO;
import storagemanagementsystem.db.Database;
import storagemanagementsystem.db.ItemDAO;
import storagemanagementsystem.model.Category;
import storagemanagementsystem.model.Item;

/**
 * Tab 1: Inventory & Stock Operations.
 * Top: search/filter bar. Center: items table. Bottom: action buttons.
 * Check In / Check Out open D1 (StockAdjustmentDialog); right-clicking a row opens P1 (JPopupMenu).
 * Admins also get Add / Edit / Delete Item.
 */
public class InventoryPanel extends JPanel implements Refreshable {

    // First entry in the filter; id 0 means "no category filter"
    private static final Category ALL_CATEGORIES = new Category(0, "All Categories");

    private final MainAppFrame app;
    private final boolean admin;

    JLabel Search_lb = new JLabel("Search:");
    JTextField Search_txtF = new JTextField(25);
    JLabel Filter_lb = new JLabel("Filter by:");
    JComboBox<Category> comboBox = new JComboBox<>();
    // True while the combo box is being refilled, so it doesn't trigger a search for every item added
    private boolean loadingCategories = false;

    String[] columnNames = {"ID", "Name", "Barcode", "Category", "Location Code", "Quantity", "Min Threshold", "Alert Status"};
    DefaultTableModel tableModel = UiUtil.readOnlyModel(columnNames);
    JTable inventoryTable = new JTable(tableModel);
    JScrollPane scrollPane = new JScrollPane(inventoryTable);
    /** The items shown in the table, in the same order as its rows. */
    private final List<Item> shownItems = new ArrayList<>();

    JButton checkInBtn = new JButton("Check In");
    JButton checkOutBtn = new JButton("Check Out");
    JButton refreshBtn = new JButton("Refresh List");
    JButton addBtn = new JButton("Add Item");
    JButton editBtn = new JButton("Edit Item");
    JButton deleteBtn = new JButton("Delete Item");

    public InventoryPanel(MainAppFrame app) {
        this.app = app;
        this.admin = app.getUser().isAdmin();
        setLayout(new BorderLayout());

        inventoryTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        inventoryTable.getColumnModel().getColumn(0).setPreferredWidth(40);
        inventoryTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        inventoryTable.getColumnModel().getColumn(4).setPreferredWidth(140);
        inventoryTable.getColumnModel().getColumn(6).setPreferredWidth(100);
        inventoryTable.getColumnModel().getColumn(7).setCellRenderer(new UiUtil.AlertStatusRenderer());

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        topPanel.add(Search_lb);
        topPanel.add(Search_txtF);
        topPanel.add(Filter_lb);
        topPanel.add(comboBox);

        JPanel leftButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        leftButtons.add(checkInBtn);
        leftButtons.add(checkOutBtn);
        if (admin) {
            leftButtons.add(addBtn);
            leftButtons.add(editBtn);
            leftButtons.add(deleteBtn);
        }
        JPanel rightButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        rightButtons.add(refreshBtn);
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(leftButtons, BorderLayout.WEST);
        bottomPanel.add(rightButtons, BorderLayout.EAST);

        add(topPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        // ----- Event handling -----

        // The table filters as you type in the search box
        Search_txtF.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { loadItems(); }
            @Override public void removeUpdate(DocumentEvent e) { loadItems(); }
            @Override public void changedUpdate(DocumentEvent e) { loadItems(); }
        });

        // Choosing a category filters the table right away
        comboBox.addActionListener(e -> {
            if (!loadingCategories) {
                loadItems();
            }
        });

        checkInBtn.addActionListener(e -> adjustStock(StockAdjustmentDialog.Mode.CHECK_IN));
        checkOutBtn.addActionListener(e -> adjustStock(StockAdjustmentDialog.Mode.CHECK_OUT));
        refreshBtn.addActionListener(e -> {
            refreshData();
            app.setStatus("Inventory list refreshed (" + shownItems.size() + " items).");
        });
        addBtn.addActionListener(e -> addItem());
        editBtn.addActionListener(e -> editItem());
        deleteBtn.addActionListener(e -> deleteItem());

        inventoryTable.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { maybeShowPopup(e); }
            @Override public void mouseReleased(MouseEvent e) { maybeShowPopup(e); }
            @Override
            public void mouseClicked(MouseEvent e) {
                // Double-click a row to check stock in
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e) && selectedItem() != null) {
                    adjustStock(StockAdjustmentDialog.Mode.CHECK_IN);
                }
            }
        });

        refreshData();
    }

    @Override
    public void refreshData() {
        loadCategories();
        loadItems();
    }

    // ----- P1: Row Context Menu -----

    private void maybeShowPopup(MouseEvent e) {
        if (!e.isPopupTrigger()) {
            return;
        }
        int row = inventoryTable.rowAtPoint(e.getPoint());
        if (row < 0) {
            return;
        }
        inventoryTable.setRowSelectionInterval(row, row);
        buildRowMenu().show(inventoryTable, e.getX(), e.getY());
    }

    private JPopupMenu buildRowMenu() {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem checkIn = new JMenuItem("Check In...");
        JMenuItem checkOut = new JMenuItem("Check Out...");
        JMenuItem locate = new JMenuItem("Show in Barcode & Location Search");
        checkIn.addActionListener(e -> adjustStock(StockAdjustmentDialog.Mode.CHECK_IN));
        checkOut.addActionListener(e -> adjustStock(StockAdjustmentDialog.Mode.CHECK_OUT));
        locate.addActionListener(e -> {
            Item item = selectedItem();
            if (item != null) {
                app.showInBarcodeTab(item.barcode());
            }
        });
        menu.add(checkIn);
        menu.add(checkOut);
        menu.addSeparator();
        menu.add(locate);
        if (admin) {
            JMenuItem edit = new JMenuItem("Edit Item...");
            JMenuItem delete = new JMenuItem("Delete Item");
            edit.addActionListener(e -> editItem());
            delete.addActionListener(e -> deleteItem());
            menu.addSeparator();
            menu.add(edit);
            menu.add(delete);
        }
        return menu;
    }

    // ----- Actions -----

    private Item selectedItem() {
        int row = inventoryTable.getSelectedRow();
        return row < 0 || row >= shownItems.size() ? null : shownItems.get(row);
    }

    private Item requireSelection() {
        Item item = selectedItem();
        if (item == null) {
            JOptionPane.showMessageDialog(this, "Please select an item in the table first.",
                    "No item selected", JOptionPane.INFORMATION_MESSAGE);
        }
        return item;
    }

    private void adjustStock(StockAdjustmentDialog.Mode mode) {
        Item item = requireSelection();
        if (item == null) {
            return;
        }
        if (mode == StockAdjustmentDialog.Mode.CHECK_OUT && item.quantity() <= 0) {
            UiUtil.showWarning(this, "'" + item.name() + "' is out of stock, so nothing can be checked out.");
            return;
        }
        String user = app.getUser().username();
        int amount = new StockAdjustmentDialog(SwingUtilities.getWindowAncestor(this), item, mode, user).showDialog();
        if (amount == 0) {
            return;
        }
        loadItems();
        reselect(item.id());
        Item updated = selectedItem();
        String verb = mode == StockAdjustmentDialog.Mode.CHECK_IN ? "Checked in " : "Checked out ";
        String msg = verb + amount + " x '" + item.name() + "'. New quantity: "
                + (updated == null ? "?" : updated.quantity()) + ".";
        if (updated != null && updated.isLowStock()) {
            app.setStatusWarning(msg + " Warning: below minimum threshold (" + updated.minThreshold() + ").");
        } else {
            app.setStatus(msg);
        }
    }

    private void addItem() {
        if (new ItemFormDialog(SwingUtilities.getWindowAncestor(this), null, app.getUser().username()).showDialog()) {
            refreshData();
            app.setStatus("Item added.");
        }
    }

    private void editItem() {
        Item item = requireSelection();
        if (item == null) {
            return;
        }
        if (new ItemFormDialog(SwingUtilities.getWindowAncestor(this), item, app.getUser().username()).showDialog()) {
            loadItems();
            reselect(item.id());
            app.setStatus("Item " + item.id() + " updated.");
        }
    }

    private void deleteItem() {
        Item item = requireSelection();
        if (item == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete '" + item.name() + "' (" + item.barcode() + ")?\nThis cannot be undone.",
                "Delete Item", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            if (new ItemDAO(Database.getConnection()).delete(item.id())) {
                new ActivityLogDAO(Database.getConnection()).log(app.getUser().username(),
                        ActivityLogDAO.DELETE_ITEM, "Deleted item " + item.id() + " '" + item.name() + "'.");
                app.setStatus("Deleted '" + item.name() + "'.");
            }
            loadItems();
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void reselect(int itemId) {
        for (int i = 0; i < shownItems.size(); i++) {
            if (shownItems.get(i).id() == itemId) {
                inventoryTable.setRowSelectionInterval(i, i);
                return;
            }
        }
    }

    // ----- Loading -----

    /** Fills the category filter from the database, keeping the current selection if it still exists. */
    private void loadCategories() {
        Category selected = (Category) comboBox.getSelectedItem();
        loadingCategories = true;
        try {
            List<Category> categories = new CategoryDAO(Database.getConnection()).findAll();
            comboBox.removeAllItems();
            comboBox.addItem(ALL_CATEGORIES);
            for (Category c : categories) {
                comboBox.addItem(c);
            }
            comboBox.setSelectedItem(selected != null && categories.contains(selected) ? selected : ALL_CATEGORIES);
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        } finally {
            loadingCategories = false;
        }
    }

    /** Reloads the table using the search text and the selected category. */
    private void loadItems() {
        String text = Search_txtF.getText();
        Category selected = (Category) comboBox.getSelectedItem();
        Integer categoryId = (selected == null || selected.id() == 0) ? null : selected.id();
        try {
            List<Item> items = new ItemDAO(Database.getConnection()).search(text, categoryId);
            shownItems.clear();
            shownItems.addAll(items);
            tableModel.setRowCount(0);
            for (Item it : items) {
                tableModel.addRow(new Object[]{
                    it.id(), it.name(), it.barcode(), it.categoryName(), it.locationCode(),
                    it.quantity(), it.minThreshold(), it.alertStatus()
                });
            }
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }
}

package storagemanagementsystem;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;
import storagemanagementsystem.db.CategoryDAO;
import storagemanagementsystem.db.Database;
import storagemanagementsystem.db.ItemDAO;
import storagemanagementsystem.model.Category;
import storagemanagementsystem.model.Item;
import storagemanagementsystem.model.Role;

public class InventoryPanel extends JFrame {
    JLabel Search_lb = new JLabel("Search:");
    JTextField Search_txtF = new JTextField(10);
    JLabel Filter_lb = new JLabel("Filter By:");
    JComboBox<Category> comboBox = new JComboBox<>();
    // First entry in the filter; id 0 means "no category filter"
    private static final Category ALL_CATEGORIES = new Category(0, "All Categories");
    // True while the combo box is being refilled, so it doesn't trigger a search for every item added
    private boolean loadingCategories = false;

    String[] columnNames = {"ID", "Name", "Barcode", "Category", "Location Code", "Quantity", "Min Threshold", "Alert Status"};
    DefaultTableModel tableModel = new DefaultTableModel(columnNames, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    JTable inventoryTable = new JTable(tableModel);
    JScrollPane scrollPane = new JScrollPane(inventoryTable);

    JButton checkInBtn = new JButton("Check In");
    JButton checkOutBtn = new JButton("Check Out");
    JButton refreshBtn = new JButton("Refresh List");
    JButton pendingApprovalsBtn = new JButton("Pending Approvals");

    public InventoryPanel() {
        super("Inventory");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(850, 600); 
        setLocationRelativeTo(null);

      
        setLayout(new BorderLayout());

        inventoryTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

        inventoryTable.getColumnModel().getColumn(4).setPreferredWidth(110); // Location Code
        inventoryTable.getColumnModel().getColumn(6).setPreferredWidth(110); // Min Threshold

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        topPanel.add(Search_lb);
        topPanel.add(Search_txtF);
        topPanel.add(Filter_lb);
        topPanel.add(comboBox);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        bottomPanel.add(checkInBtn);
        bottomPanel.add(checkOutBtn);
        bottomPanel.add(refreshBtn);
        if (Session.getUser() != null && Session.getUser().role() == Role.ADMIN) {
            bottomPanel.add(pendingApprovalsBtn);
            pendingApprovalsBtn.addActionListener(e -> new PendingUsersDialog(this));
        }

        add(topPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        // =========================================================================
        // ***** EVENT HANDLING FOR BUTTONS  SHOULD BE ADDED HERE *****
        // =========================================================================

        // Pressing Enter in the search box runs the search
        Search_txtF.addActionListener(e -> loadItems());

        // Choosing a category filters the table right away
        comboBox.addActionListener(e -> {
            if (!loadingCategories) {
                loadItems();
            }
        });

        // Refresh reloads categories (in case an admin added one) and the items
        refreshBtn.addActionListener(e -> {
            loadCategories();
            loadItems();
        });

        loadCategories();
        loadItems();

        setVisible(true);
    }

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
            showDbError(ex);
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
            tableModel.setRowCount(0);
            for (Item it : items) {
                tableModel.addRow(new Object[]{
                    it.id(), it.name(), it.barcode(), it.categoryName(), it.locationCode(),
                    it.quantity(), it.minThreshold(), it.alertStatus()
                });
            }
        } catch (SQLException ex) {
            showDbError(ex);
        }
    }

    private void showDbError(SQLException ex) {
        JOptionPane.showMessageDialog(this, "Database error:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}
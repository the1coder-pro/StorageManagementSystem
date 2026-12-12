package storagemanagementsystem;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import storagemanagementsystem.db.ActivityLogDAO;
import storagemanagementsystem.db.Database;
import storagemanagementsystem.db.ItemDAO;
import storagemanagementsystem.model.User;

/**
 * W2: Main Application Shell. Holds the role-filtered JTabbedPane and the status message area.
 * Operators see Tabs 1 and 2 only; Tabs 3 and 4 are not added for them (TDD section 3.1).
 */
public class MainAppFrame extends JFrame {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel statusLabel = new JLabel(" ");
    private final User user;

    public MainAppFrame(User user) {
        super("Storage Management System");
        this.user = user;
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1000, 650);
        setMinimumSize(new Dimension(800, 500));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(buildHeader(), BorderLayout.NORTH);

        BarcodePanel barcodePanel = new BarcodePanel(this);
        tabs.addTab("Inventory & Stock Ops", new InventoryPanel(this));
        tabs.addTab("Barcode & Location Search", barcodePanel);
        if (user.isAdmin()) {
            tabs.addTab("Structure & Thresholds", new StructurePanel(this));
            tabs.addTab("Users & System Logs", new AdminPanel(this));
        }
        // Reload a tab when it is opened, so changes made in other tabs show up
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedComponent() instanceof Refreshable r) {
                r.refreshData();
            }
        });
        add(tabs, BorderLayout.CENTER);

        statusLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        add(statusLabel, BorderLayout.SOUTH);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApp();
            }
        });

        showLowStockSummary();
        setVisible(true);
    }

    public User getUser() {
        return user;
    }

    /** Shows a message in the status area at the bottom of the window. */
    public void setStatus(String message) {
        statusLabel.setForeground(Color.DARK_GRAY);
        statusLabel.setText("[" + LocalTime.now().format(TIME) + "]  " + message);
    }

    /** Shows a warning (in red) in the status area. */
    public void setStatusWarning(String message) {
        setStatus(message);
        statusLabel.setForeground(UiUtil.OUT_COLOR);
    }

    /** Switches to Tab 2 and looks up the given barcode there. */
    public void showInBarcodeTab(String barcode) {
        for (int i = 0; i < tabs.getTabCount(); i++) {
            if (tabs.getComponentAt(i) instanceof BarcodePanel bp) {
                tabs.setSelectedIndex(i);
                bp.lookUp(barcode);
                return;
            }
        }
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        JLabel who = new JLabel("Logged in as " + user.username() + "  (" + user.role() + ")");
        who.setFont(who.getFont().deriveFont(Font.BOLD));
        header.add(who, BorderLayout.WEST);

        JButton logoutBtn = new JButton("Logout");
        logoutBtn.addActionListener(e -> logout());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.add(logoutBtn);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private void showLowStockSummary() {
        try {
            int low = new ItemDAO(Database.getConnection()).findLowStock().size();
            if (low > 0) {
                setStatusWarning(low + " item(s) are below their minimum stock threshold.");
            } else {
                setStatus("Welcome, " + user.username() + ". All items are above their minimum threshold.");
            }
        } catch (SQLException ex) {
            setStatusWarning("Could not check stock levels: " + ex.getMessage());
        }
    }

    private void logout() {
        int answer = JOptionPane.showConfirmDialog(this, "Log out of the system?", "Logout", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            new ActivityLogDAO(Database.getConnection()).log(user.username(), ActivityLogDAO.LOGOUT, "Logged out");
        } catch (SQLException ignored) {
            // logging out should still work if the log can't be written
        }
        Session.setUser(null);
        dispose();
        new Login();
    }

    private void exitApp() {
        Database.close();
        dispose();
        System.exit(0);
    }
}

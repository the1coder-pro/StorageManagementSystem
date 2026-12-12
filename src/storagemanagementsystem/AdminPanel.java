package storagemanagementsystem;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import storagemanagementsystem.db.ActivityLogDAO;
import storagemanagementsystem.db.Database;
import storagemanagementsystem.db.UserDAO;
import storagemanagementsystem.model.ActivityLog;
import storagemanagementsystem.model.Role;
import storagemanagementsystem.model.User;

/**
 * Tab 4: Users & System Logs (Admin only).
 * "User Management" lists accounts and creates, approves and deletes them.
 * "Activity Logs" shows the newest entries of activity_logs.
 */
public class AdminPanel extends JPanel implements Refreshable {

    private static final int LOG_LIMIT = 500;
    private static final int MIN_PASSWORD_LENGTH = 4;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final MainAppFrame app;

    private final DefaultTableModel userModel = UiUtil.readOnlyModel("Username", "Assigned Role", "Status");
    private final JTable userTable = new JTable(userModel);
    private final List<User> shownUsers = new ArrayList<>();
    private final JTextField usernameField = new JTextField(14);
    private final JPasswordField passwordField = new JPasswordField(14);
    private final JComboBox<Role> roleBox = new JComboBox<>(Role.values());
    private final JButton createBtn = new JButton("Create User");
    private final JButton deleteBtn = new JButton("Delete User");
    private final JButton approveBtn = new JButton("Approve User");

    private final DefaultTableModel logModel = UiUtil.readOnlyModel("Time", "User", "Action", "Details");
    private final JTable logTable = new JTable(logModel);
    private final JButton refreshLogsBtn = new JButton("Refresh Logs");

    private final JTabbedPane innerTabs = new JTabbedPane();

    public AdminPanel(MainAppFrame app) {
        this.app = app;
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        innerTabs.addTab("User Management", buildUserTab());
        innerTabs.addTab("Activity Logs", buildLogTab());
        innerTabs.addChangeListener(e -> refreshData());
        add(innerTabs, BorderLayout.CENTER);

        createBtn.addActionListener(e -> createUser());
        deleteBtn.addActionListener(e -> deleteUser());
        approveBtn.addActionListener(e -> approveUser());
        refreshLogsBtn.addActionListener(e -> loadLogs());

        refreshData();
    }

    private JComponent buildUserTab() {
        userTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        roleBox.setSelectedItem(Role.OPERATOR);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("New User"));
        form.add(new JLabel("Username:"), UiUtil.cell(0, 0));
        form.add(usernameField, UiUtil.cell(1, 0));
        form.add(new JLabel("Password:"), UiUtil.cell(0, 1));
        form.add(passwordField, UiUtil.cell(1, 1));
        form.add(new JLabel("Role:"), UiUtil.cell(0, 2));
        form.add(roleBox, UiUtil.cell(1, 2));
        GridBagConstraints c = UiUtil.cell(1, 3);
        c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.EAST;
        form.add(createBtn, c);

        JPanel selectedActions = new JPanel(new GridLayout(2, 1, 0, 6));
        selectedActions.setBorder(BorderFactory.createTitledBorder("Selected User"));
        selectedActions.add(approveBtn);
        selectedActions.add(deleteBtn);
        approveBtn.setToolTipText("Activate an account that was registered from the login window");

        JPanel side = new JPanel(new BorderLayout(0, 8));
        side.add(form, BorderLayout.NORTH);
        side.add(selectedActions, BorderLayout.CENTER);
        JPanel sideWrapper = new JPanel(new BorderLayout());
        sideWrapper.add(side, BorderLayout.NORTH);

        JPanel panel = new JPanel(new BorderLayout(8, 0));
        panel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        panel.add(new JScrollPane(userTable), BorderLayout.CENTER);
        panel.add(sideWrapper, BorderLayout.EAST);
        return panel;
    }

    private JComponent buildLogTab() {
        logTable.getColumnModel().getColumn(0).setPreferredWidth(140);
        logTable.getColumnModel().getColumn(1).setPreferredWidth(90);
        logTable.getColumnModel().getColumn(2).setPreferredWidth(110);
        logTable.getColumnModel().getColumn(3).setPreferredWidth(400);

        JPanel top = new JPanel(new BorderLayout());
        top.add(new JLabel("Newest " + LOG_LIMIT + " entries, newest first"), BorderLayout.WEST);
        top.add(refreshLogsBtn, BorderLayout.EAST);

        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(logTable), BorderLayout.CENTER);
        return panel;
    }

    @Override
    public void refreshData() {
        loadUsers();
        loadLogs();
    }

    // ----- Users -----

    private void loadUsers() {
        try {
            List<User> users = new UserDAO(Database.getConnection()).findAll();
            shownUsers.clear();
            shownUsers.addAll(users);
            userModel.setRowCount(0);
            for (User u : users) {
                userModel.addRow(new Object[]{u.username(), u.role(), u.status()});
            }
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private User selectedUser() {
        int row = userTable.getSelectedRow();
        if (row < 0) {
            UiUtil.showWarning(this, "Select a user in the list first.");
            return null;
        }
        return shownUsers.get(row);
    }

    private void createUser() {
        String username = usernameField.getText().trim();
        char[] password = passwordField.getPassword();
        Role role = (Role) roleBox.getSelectedItem();
        try {
            if (username.isEmpty() || username.length() > 50) {
                UiUtil.showWarning(this, "Username is required (at most 50 characters).");
                return;
            }
            if (password.length < MIN_PASSWORD_LENGTH) {
                UiUtil.showWarning(this, "Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
                return;
            }
            new UserDAO(Database.getConnection()).create(username, password, role);
            log(ActivityLogDAO.CREATE_USER, "Created user " + username + " as " + role + ".");
            usernameField.setText("");
            passwordField.setText("");
            loadUsers();
            app.setStatus("User " + username + " created as " + role + ".");
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private void deleteUser() {
        User user = selectedUser();
        if (user == null) {
            return;
        }
        if (user.id() == app.getUser().id()) {
            UiUtil.showWarning(this, "You can't delete the account you are logged in with.");
            return;
        }
        try {
            UserDAO dao = new UserDAO(Database.getConnection());
            if (user.isAdmin() && !user.isPending() && dao.countActiveAdmins() <= 1) {
                UiUtil.showWarning(this, "This is the last admin account and can't be deleted.");
                return;
            }
            int answer = JOptionPane.showConfirmDialog(this, "Delete user " + user.username() + "?",
                    "Delete User", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
            dao.delete(user.id());
            log(ActivityLogDAO.DELETE_USER, "Deleted user " + user.username() + ".");
            loadUsers();
            app.setStatus("User " + user.username() + " deleted.");
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void approveUser() {
        User user = selectedUser();
        if (user == null) {
            return;
        }
        if (!user.isPending()) {
            UiUtil.showWarning(this, user.username() + " is already active.");
            return;
        }
        try {
            new UserDAO(Database.getConnection()).approveUser(user.id());
            log(ActivityLogDAO.APPROVE_USER, "Approved user " + user.username() + ".");
            loadUsers();
            app.setStatus("User " + user.username() + " approved and can now log in.");
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    // ----- Logs -----

    private void loadLogs() {
        try {
            List<ActivityLog> logs = new ActivityLogDAO(Database.getConnection()).findRecent(LOG_LIMIT);
            logModel.setRowCount(0);
            for (ActivityLog log : logs) {
                logModel.addRow(new Object[]{
                    log.timestamp() == null ? "" : log.timestamp().format(TIME),
                    log.username(), log.actionType(), log.details()
                });
            }
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void log(String action, String details) throws SQLException {
        new ActivityLogDAO(Database.getConnection()).log(app.getUser().username(), action, details);
    }
}

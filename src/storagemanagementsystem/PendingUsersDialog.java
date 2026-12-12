package storagemanagementsystem;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;
import storagemanagementsystem.db.Database;
import storagemanagementsystem.db.UserDAO;
import storagemanagementsystem.model.User;

public class PendingUsersDialog extends JDialog {

    private final DefaultTableModel model = new DefaultTableModel(new String[]{"User ID", "Username", "Role"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public PendingUsersDialog(JFrame owner) {
        super(owner, "Pending User Approvals", true);
        setSize(450, 300);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(10, 10));

        JButton btnApprove = new JButton("Approve");
        JButton btnReject = new JButton("Reject");
        JButton btnClose = new JButton("Close");

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        btnPanel.add(btnApprove);
        btnPanel.add(btnReject);
        btnPanel.add(btnClose);

        add(new JScrollPane(table), BorderLayout.CENTER);
        add(btnPanel, BorderLayout.SOUTH);

        btnApprove.addActionListener(e -> approveSelected());
        btnReject.addActionListener(e -> rejectSelected());
        btnClose.addActionListener(e -> dispose());

        loadPending();
        setVisible(true);
    }

    private void loadPending() {
        model.setRowCount(0);
        try {
            List<User> pending = new UserDAO(Database.getConnection()).findPendingUsers();
            for (User u : pending) {
                model.addRow(new Object[]{u.id(), u.username(), u.role()});
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void approveSelected() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Select a user first.");
            return;
        }
        int userId = (int) model.getValueAt(row, 0);
        try {
            new UserDAO(Database.getConnection()).approveUser(userId);
            loadPending();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void rejectSelected() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Select a user first.");
            return;
        }
        int userId = (int) model.getValueAt(row, 0);
        try {
            new UserDAO(Database.getConnection()).delete(userId);
            loadPending();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
package storagemanagementsystem;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.util.Arrays;
import storagemanagementsystem.db.Database;
import storagemanagementsystem.db.UserDAO;
import storagemanagementsystem.model.Role;

public class RegisterFrame extends JFrame {

    private final JTextField txtUsername = new JTextField(15);
    private final JPasswordField txtPassword = new JPasswordField(15);
    private final JPasswordField txtConfirm = new JPasswordField(15);
    private final JButton btnRegister = new JButton("Register");
    private final JButton btnBack = new JButton("Back to Login");
    private final GridBagLayout layout = new GridBagLayout();
    private final GridBagConstraints c = new GridBagConstraints();

    public RegisterFrame() {
        super("Register New Account");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(420, 310);
        setLocationRelativeTo(null);
        setLayout(layout);

        JLabel title = new JLabel("Create New Account");
        title.setFont(new Font("Arial", Font.BOLD, 18));

        JPanel btnPanel = new JPanel();
        btnPanel.add(btnRegister);
        btnPanel.add(btnBack);

        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(8, 10, 8, 10);

        addComponent(title, 0, 0, 2, 1);
        addComponent(new JLabel("Username:"), 1, 0, 1, 1);
        addComponent(txtUsername, 1, 1, 1, 1);
        addComponent(new JLabel("Password:"), 2, 0, 1, 1);
        addComponent(txtPassword, 2, 1, 1, 1);
        addComponent(new JLabel("Confirm Password:"), 3, 0, 1, 1);
        addComponent(txtConfirm, 3, 1, 1, 1);

        c.fill = GridBagConstraints.NONE;
        addComponent(btnPanel, 4, 0, 2, 1);

        btnRegister.addActionListener(e -> handleRegister());
        btnBack.addActionListener(e -> {
            dispose();
            new Login();
        });

        setVisible(true);
    }

    private void addComponent(Component component, int row, int column, int width, int height) {
        c.gridx = column;
        c.gridy = row;
        c.gridwidth = width;
        c.gridheight = height;
        layout.setConstraints(component, c);
        add(component);
    }

    private void handleRegister() {
        String username = txtUsername.getText().trim();
        char[] password = txtPassword.getPassword();
        char[] confirm = txtConfirm.getPassword();

        try {
            if (username.isEmpty() || password.length == 0) {
                JOptionPane.showMessageDialog(this, "Username and password are required.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!Arrays.equals(password, confirm)) {
                JOptionPane.showMessageDialog(this, "Passwords do not match.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            new UserDAO(Database.getConnection()).registerPending(username, password, Role.OPERATOR);
            JOptionPane.showMessageDialog(
                    this,
                    "Account registered successfully.\nPlease wait for Admin approval before logging in.",
                    "Pending Approval",
                    JOptionPane.INFORMATION_MESSAGE
            );
            dispose();
            new Login();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Registration failed (username may already exist):\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirm, '\0');
        }
    }
}
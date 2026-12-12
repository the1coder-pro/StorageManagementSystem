package storagemanagementsystem;
// * means all element from the library
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;
import java.util.Arrays;
import storagemanagementsystem.db.ActivityLogDAO;
import storagemanagementsystem.db.Database;
import storagemanagementsystem.db.UserDAO;
import storagemanagementsystem.model.User;
import storagemanagementsystem.db.DatabaseInitializer;

public class Login extends JFrame implements ActionListener {
    JLabel Welcome_label = new JLabel("Authentication");
   JLabel lblUsername = new JLabel("Username:");
   JLabel lblPassword = new JLabel("Password:");
   JTextField txtUsername  = new JTextField(15);
   JPasswordField txtPassword = new JPasswordField(15);
   JButton btnLogin = new JButton("Login");
   JButton btnClear = new JButton("Clear");
    JButton btnRegister = new JButton("Register");
    JButton btnReset = new JButton("Forgot Password / Reset System");
   private GridBagLayout layout;
   private GridBagConstraints c = new GridBagConstraints();

    public Login() {
        super("Storage Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(420, 320);
        setLocationRelativeTo(null);
        layout = new GridBagLayout();
        setLayout(layout);
        JPanel BTN_panel = new JPanel();
        BTN_panel.add(btnLogin);
        BTN_panel.add(btnClear);
        BTN_panel.add(btnRegister);

        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(10, 10, 10, 10);
        Welcome_label.setFont(new Font("Arial",Font.BOLD,20));
        addComponent(Welcome_label,0,1,2,1);
        addComponent(lblUsername,1,0,1,1);
        addComponent(txtUsername,1,1,1,1);

        addComponent(lblPassword,2,0,1,1);
        addComponent(txtPassword,2,1,1,1);
        addComponent(btnReset, 4, 0, 2, 1);

        c.fill = GridBagConstraints.NONE;
        addComponent(BTN_panel,3,0,2,1);
        btnLogin.addActionListener(this);
        btnClear.addActionListener(this);
        btnRegister.addActionListener(this);
        btnReset.addActionListener(this);
        getRootPane().setDefaultButton(btnLogin); // Enter logs in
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

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnLogin) {

            String username = txtUsername.getText().trim();
            char[] password = txtPassword.getPassword();
            try {
                UserDAO userDAO = new UserDAO(Database.getConnection());
                User user = userDAO.authenticate(username, password);
                if (user != null) {
                    Session.setUser(user);
                    new ActivityLogDAO(Database.getConnection()).log(user.username(), ActivityLogDAO.LOGIN, "Logged in as " + user.role());
                    new MainAppFrame(user);
                    dispose();
                } else if (userDAO.isPending(username)) {
                    JOptionPane.showMessageDialog(this, "Your account is pending Admin approval.", "Account Not Active", JOptionPane.WARNING_MESSAGE);
                    txtPassword.setText("");
                } else {
                    JOptionPane.showMessageDialog(this, "Wrong! Username or Password is not correct.", "Login failed", JOptionPane.ERROR_MESSAGE);
                    txtPassword.setText("");
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Cannot connect to the database:\n" + ex.getMessage(), "Database error", JOptionPane.ERROR_MESSAGE);
            } finally {
                Arrays.fill(password, '\0');
            }
        }
        if (e.getSource() == btnClear) {
            txtUsername.setText("");
            txtPassword.setText("");
        }
        if (e.getSource() == btnRegister) {
            dispose();
            new RegisterFrame();
        }
        if (e.getSource() == btnReset) {
            handleResetSystem();
        }
    }
    private void handleResetSystem() {
        String input = JOptionPane.showInputDialog(
                this,
                "WARNING: This will permanently delete ALL data and users!\nType RESET to confirm:",
                "Reset System",
                JOptionPane.WARNING_MESSAGE
        );
        if (input != null && input.trim().equalsIgnoreCase("RESET")) {
            try {
                DatabaseInitializer.resetDatabase();
                JOptionPane.showMessageDialog(this, "System reset complete.");
                dispose();
                new WelcomeSetupFrame();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Reset failed:\n" + ex.getMessage(), "Database error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

}

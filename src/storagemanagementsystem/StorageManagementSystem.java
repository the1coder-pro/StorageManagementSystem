/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package storagemanagementsystem;
import javax.swing.*;
import java.sql.SQLException;
import storagemanagementsystem.db.DatabaseInitializer;
/**
 *
 * @author ali, hassan, mhmd
 */
public class StorageManagementSystem {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                DatabaseInitializer.init();
                if (DatabaseInitializer.isFirstRun()) {
                    new WelcomeSetupFrame();
                } else {
                    new Login();
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(null, "Cannot connect to the database:\n" + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
            }
        });

    }
    
}

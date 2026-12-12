package storagemanagementsystem;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import storagemanagementsystem.db.Database;
import storagemanagementsystem.db.ItemDAO;
import storagemanagementsystem.db.LocationDAO;
import storagemanagementsystem.model.Item;
import storagemanagementsystem.model.Location;

/**
 * Tab 2: Barcode & Location Search. Type or scan a barcode (a scanner "types" it and presses Enter),
 * see the item card, and move the item to another location. Moves are logged as REASSIGN.
 */
public class BarcodePanel extends JPanel implements Refreshable {

    private final MainAppFrame app;

    private final JTextField barcodeField = new JTextField(18);
    private final JButton searchBtn = new JButton("Search");

    private final JLabel idValue = new JLabel("-");
    private final JLabel barcodeValue = new JLabel("-");
    private final JLabel nameValue = new JLabel("No item selected");
    private final JLabel categoryValue = new JLabel("-");
    private final JLabel quantityValue = new JLabel("-");
    private final JLabel thresholdValue = new JLabel("-");
    private final JLabel alertValue = new JLabel("-");
    private final JLabel currentLocationValue = new JLabel("-");
    private final JComboBox<Location> locationBox = new JComboBox<>();

    private final JButton updateBtn = new JButton("Update Location");
    private final JButton clearBtn = new JButton("Clear");

    /** The item currently shown in the card, or null. */
    private Item current;

    public BarcodePanel(MainAppFrame app) {
        this.app = app;
        setLayout(new GridBagLayout());

        JPanel content = new JPanel(new GridBagLayout());
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Barcode input row
        JPanel inputRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JLabel barcodeLabel = new JLabel("Barcode:");
        barcodeLabel.setFont(barcodeLabel.getFont().deriveFont(Font.BOLD));
        inputRow.add(barcodeLabel);
        inputRow.add(barcodeField);
        inputRow.add(searchBtn);
        GridBagConstraints c = UiUtil.cell(0, 0);
        content.add(inputRow, c);

        // Item info card
        content.add(buildCard(), UiUtil.cell(0, 1));

        // Buttons
        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.add(updateBtn);
        buttons.add(clearBtn);
        content.add(buttons, UiUtil.cell(0, 2));

        add(content); // GridBagLayout with no constraints keeps the content centred

        barcodeField.addActionListener(e -> lookUp(barcodeField.getText()));
        searchBtn.addActionListener(e -> lookUp(barcodeField.getText()));
        updateBtn.addActionListener(e -> updateLocation());
        clearBtn.addActionListener(e -> clear());

        loadLocations();
        showItem(null);
    }

    private JPanel buildCard() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Item Info"),
                BorderFactory.createEmptyBorder(6, 10, 10, 10)));
        card.setPreferredSize(new Dimension(380, 330));

        idValue.setFont(idValue.getFont().deriveFont(Font.BOLD));
        barcodeValue.setFont(barcodeValue.getFont().deriveFont(Font.BOLD));
        nameValue.setFont(nameValue.getFont().deriveFont(Font.BOLD, 20f));
        for (JLabel l : new JLabel[]{categoryValue, quantityValue, thresholdValue, alertValue, currentLocationValue}) {
            l.setFont(l.getFont().deriveFont(Font.BOLD));
        }

        JPanel idRow = new JPanel(new BorderLayout());
        idRow.add(pair("ID: ", idValue), BorderLayout.WEST);
        idRow.add(pair("Barcode: ", barcodeValue), BorderLayout.EAST);
        GridBagConstraints c = UiUtil.cell(0, 0);
        c.gridwidth = 2;
        card.add(idRow, c);

        c = UiUtil.cell(0, 1);
        c.gridwidth = 2;
        card.add(new JLabel("Item Title:"), c);
        c = UiUtil.cell(0, 2);
        c.gridwidth = 2;
        card.add(nameValue, c);

        int row = 3;
        addRow(card, row++, "Category:", categoryValue);
        addRow(card, row++, "Quantity:", quantityValue);
        addRow(card, row++, "Min Threshold:", thresholdValue);
        addRow(card, row++, "Alert Status:", alertValue);
        addRow(card, row++, "Current Location:", currentLocationValue);
        addRow(card, row, "Move to:", locationBox);
        return card;
    }

    private static JPanel pair(String label, JLabel value) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        p.add(new JLabel(label));
        p.add(value);
        return p;
    }

    private static void addRow(JPanel panel, int row, String label, JComponent value) {
        panel.add(new JLabel(label), UiUtil.cell(0, row));
        GridBagConstraints c = UiUtil.cell(1, row);
        c.weightx = 1;
        panel.add(value, c);
    }

    @Override
    public void refreshData() {
        loadLocations();
        if (current != null) {
            lookUp(current.barcode());
        }
    }

    /** Finds the item with this barcode and shows it in the card. */
    public void lookUp(String barcode) {
        String code = barcode == null ? "" : barcode.trim();
        barcodeField.setText(code);
        if (code.isEmpty()) {
            UiUtil.showWarning(this, "Enter or scan a barcode first.");
            return;
        }
        try {
            Item item = new ItemDAO(Database.getConnection()).findByBarcode(code);
            showItem(item);
            if (item == null) {
                app.setStatusWarning("No item found with barcode " + code + ".");
            } else {
                app.setStatus("Found '" + item.name() + "' at " + item.locationCode() + ".");
            }
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void showItem(Item item) {
        current = item;
        boolean found = item != null;
        idValue.setText(found ? String.valueOf(item.id()) : "-");
        barcodeValue.setText(found ? item.barcode() : "-");
        nameValue.setText(found ? item.name() : "No item selected");
        categoryValue.setText(found ? item.categoryName() : "-");
        quantityValue.setText(found ? item.quantity() + " pcs" : "-");
        thresholdValue.setText(found ? item.minThreshold() + " pcs" : "-");
        alertValue.setText(found ? item.alertStatus() : "-");
        alertValue.setForeground(found ? UiUtil.alertColor(item.alertStatus()) : Color.DARK_GRAY);
        currentLocationValue.setText(found ? item.locationCode() : "-");
        if (found) {
            selectLocation(item.locationId());
        }
        locationBox.setEnabled(found);
        updateBtn.setEnabled(found);
    }

    private void loadLocations() {
        Location selected = (Location) locationBox.getSelectedItem();
        try {
            locationBox.removeAllItems();
            for (Location loc : new LocationDAO(Database.getConnection()).findAll()) {
                locationBox.addItem(loc);
            }
            if (selected != null) {
                selectLocation(selected.id());
            }
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void selectLocation(int locationId) {
        for (int i = 0; i < locationBox.getItemCount(); i++) {
            if (locationBox.getItemAt(i).id() == locationId) {
                locationBox.setSelectedIndex(i);
                return;
            }
        }
    }

    private void updateLocation() {
        if (current == null) {
            return;
        }
        Location target = (Location) locationBox.getSelectedItem();
        if (target == null) {
            UiUtil.showWarning(this, "Choose a location to move the item to.");
            return;
        }
        if (target.id() == current.locationId()) {
            UiUtil.showWarning(this, "The item is already at " + target.code() + ".");
            return;
        }
        try {
            boolean ok = new ItemDAO(Database.getConnection())
                    .reassignLocation(current.id(), target.id(), app.getUser().username());
            if (ok) {
                String from = current.locationCode();
                lookUp(current.barcode());
                app.setStatus("Moved '" + current.name() + "' from " + from + " to " + target.code() + ".");
            } else {
                UiUtil.showWarning(this, "The item no longer exists. It may have been deleted.");
                showItem(null);
            }
        } catch (SQLException ex) {
            UiUtil.showDbError(this, ex);
        }
    }

    private void clear() {
        barcodeField.setText("");
        showItem(null);
        barcodeField.requestFocusInWindow();
    }
}

package storagemanagementsystem.model;

/** A row of the categories table. toString() lets it go straight into a JComboBox. */
public record Category(int id, String name) {

    @Override
    public String toString() {
        return name;
    }
}

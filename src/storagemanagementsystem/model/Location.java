package storagemanagementsystem.model;

/** A row of the locations table, e.g. code "Aisle1-ShelfB-Bin3". */
public record Location(int id, String code, String description) {

    @Override
    public String toString() {
        return description == null || description.isBlank() ? code : code + " (" + description + ")";
    }
}

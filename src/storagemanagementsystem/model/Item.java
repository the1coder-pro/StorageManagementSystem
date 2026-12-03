package storagemanagementsystem.model;

/**
 * An item joined with its category name and location code,
 * matching the columns of the Inventory table in Tab 1.
 */
public record Item(int id, String barcode, String name,
                   int categoryId, String categoryName,
                   int locationId, String locationCode,
                   int quantity, int minThreshold) {

    public boolean isLowStock() {
        return quantity < minThreshold;
    }

    /** Text for the "Alert Status" column. */
    public String alertStatus() {
        if (quantity == 0) {
            return "OUT OF STOCK";
        }
        return isLowStock() ? "LOW STOCK" : "OK";
    }
}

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
        return StockRules.isLowStock(quantity, minThreshold);
    }

    /** Text for the "Alert Status" column. */
    public String alertStatus() {
        return StockRules.alertStatus(quantity, minThreshold);
    }

    /** Shown in combo boxes, e.g. "8GB DDR4 RAM (4050)". */
    @Override
    public String toString() {
        return name + " (" + barcode + ")";
    }
}

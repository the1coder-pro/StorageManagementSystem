package storagemanagementsystem.model;

/**
 * Business rules for stock levels, kept free of Swing and JDBC so JUnit can test them directly
 * (TDD section 5).
 */
public final class StockRules {

    public static final String STATUS_OK = "OK";
    public static final String STATUS_LOW = "LOW STOCK";
    public static final String STATUS_OUT = "OUT OF STOCK";

    private StockRules() {
    }

    /** A check-in or check-out amount must be a whole number greater than 0. */
    public static boolean isValidAmount(int amount) {
        return amount > 0;
    }

    /** Check-out is allowed only for a valid amount that does not take stock below 0. */
    public static boolean canCheckOut(int currentStock, int amount) {
        return isValidAmount(amount) && currentStock - amount >= 0;
    }

    /** A min threshold can be 0 (no warning) or more, never negative. */
    public static boolean isValidThreshold(int threshold) {
        return threshold >= 0;
    }

    public static boolean isLowStock(int quantity, int minThreshold) {
        return quantity < minThreshold;
    }

    /** Text for the "Alert Status" column and the barcode info card. */
    public static String alertStatus(int quantity, int minThreshold) {
        if (quantity <= 0) {
            return STATUS_OUT;
        }
        return isLowStock(quantity, minThreshold) ? STATUS_LOW : STATUS_OK;
    }

    /**
     * Parses a whole number typed by the user.
     * @return the number, or null if the text is blank or not a whole number.
     */
    public static Integer parseWholeNumber(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

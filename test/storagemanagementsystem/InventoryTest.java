package storagemanagementsystem;

import org.junit.jupiter.api.Test;
import storagemanagementsystem.model.Item;
import storagemanagementsystem.model.StockRules;

import static org.junit.jupiter.api.Assertions.*;

/** Business logic tests for stock operations (TDD section 5). No database needed. */
public class InventoryTest {

    private static Item item(int quantity, int minThreshold) {
        return new Item(3, "4050", "8GB DDR4 RAM", 3, "RAM", 1, "Aisle1-ShelfA-Bin1", quantity, minThreshold);
    }

    // The example test from the TDD
    @Test
    public void testCheckOutFailsWhenStockIsInsufficient() {
        int currentStock = 5;
        int checkOutAmount = 10;

        boolean canCheckOut = StockRules.canCheckOut(currentStock, checkOutAmount);
        assertFalse(canCheckOut, "Check out should not be allowed when requested amount exceeds current stock.");
    }

    @Test
    public void testCheckOutAllowedWhenStockIsEnough() {
        assertTrue(StockRules.canCheckOut(10, 4));
    }

    @Test
    public void testCheckOutOfExactStockLeavesZero() {
        assertTrue(StockRules.canCheckOut(5, 5), "Checking out all remaining stock should be allowed.");
    }

    @Test
    public void testCheckOutFromEmptyStockFails() {
        assertFalse(StockRules.canCheckOut(0, 1));
    }

    @Test
    public void testZeroOrNegativeAmountIsRejected() {
        assertFalse(StockRules.isValidAmount(0));
        assertFalse(StockRules.isValidAmount(-3));
        assertFalse(StockRules.canCheckOut(10, 0));
        assertFalse(StockRules.canCheckOut(10, -5), "A negative check-out must not be allowed to add stock.");
        assertTrue(StockRules.isValidAmount(1));
    }

    @Test
    public void testThresholdValidation() {
        assertTrue(StockRules.isValidThreshold(0));
        assertTrue(StockRules.isValidThreshold(10));
        assertFalse(StockRules.isValidThreshold(-1));
    }

    @Test
    public void testAlertStatusOk() {
        assertEquals(StockRules.STATUS_OK, item(20, 5).alertStatus());
        assertFalse(item(20, 5).isLowStock());
    }

    @Test
    public void testAlertStatusAtThresholdIsOk() {
        assertEquals(StockRules.STATUS_OK, item(5, 5).alertStatus(),
                "Quantity equal to the threshold is not below it.");
    }

    @Test
    public void testAlertStatusLowStock() {
        assertEquals(StockRules.STATUS_LOW, item(3, 10).alertStatus());
        assertTrue(item(3, 10).isLowStock());
    }

    @Test
    public void testAlertStatusOutOfStock() {
        assertEquals(StockRules.STATUS_OUT, item(0, 5).alertStatus());
        assertEquals(StockRules.STATUS_OUT, item(0, 0).alertStatus());
    }

    @Test
    public void testParseWholeNumber() {
        assertEquals(12, StockRules.parseWholeNumber(" 12 "));
        assertNull(StockRules.parseWholeNumber("abc"));
        assertNull(StockRules.parseWholeNumber("1.5"));
        assertNull(StockRules.parseWholeNumber(""));
        assertNull(StockRules.parseWholeNumber(null));
    }
}

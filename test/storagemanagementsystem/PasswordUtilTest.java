package storagemanagementsystem;

import org.junit.jupiter.api.Test;
import storagemanagementsystem.db.PasswordUtil;

import static org.junit.jupiter.api.Assertions.*;

/** Tests the password hashing used by the login window. No database needed. */
public class PasswordUtilTest {

    @Test
    public void testCorrectPasswordVerifies() {
        String stored = PasswordUtil.hash("admin123".toCharArray());
        assertTrue(PasswordUtil.verify("admin123".toCharArray(), stored));
    }

    @Test
    public void testWrongPasswordFails() {
        String stored = PasswordUtil.hash("admin123".toCharArray());
        assertFalse(PasswordUtil.verify("admin124".toCharArray(), stored));
    }

    @Test
    public void testSamePasswordGivesDifferentHashes() {
        String a = PasswordUtil.hash("secret".toCharArray());
        String b = PasswordUtil.hash("secret".toCharArray());
        assertNotEquals(a, b, "Each hash should use its own random salt.");
    }

    @Test
    public void testPasswordIsNotStoredInPlainText() {
        String stored = PasswordUtil.hash("operator123".toCharArray());
        assertFalse(stored.contains("operator123"));
    }

    @Test
    public void testMalformedStoredHashFails() {
        assertFalse(PasswordUtil.verify("x".toCharArray(), null));
        assertFalse(PasswordUtil.verify("x".toCharArray(), "not-a-hash"));
        assertFalse(PasswordUtil.verify("x".toCharArray(), "abc:def:ghi"));
    }

    @Test
    public void testSampleAccountHashFromSchemaVerifies() {
        // The admin row inserted by database/schema.sql
        String adminHash = "65536:8uB2W+4RAsJf+RRMM9uirQ==:JTY5FfhZQaDIOv0ypFtXxl/FlvH+fFDNrbPkrfcIz9s=";
        assertTrue(PasswordUtil.verify("admin123".toCharArray(), adminHash));
    }
}

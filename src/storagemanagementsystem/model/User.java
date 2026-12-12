package storagemanagementsystem.model;

/**
 * A row of the users table (the password hash is never loaded into this object).
 * status is ACTIVE, or PENDING for a self-registered account waiting for Admin approval.
 */
public record User(int id, String username, Role role, String status) {

    public static final String ACTIVE = "ACTIVE";
    public static final String PENDING = "PENDING";

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public boolean isPending() {
        return PENDING.equals(status);
    }
}

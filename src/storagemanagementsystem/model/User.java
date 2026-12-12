package storagemanagementsystem.model;

/** A row of the users table (the password hash is never loaded into this object). */
public record User(int id, String username, Role role) {

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}

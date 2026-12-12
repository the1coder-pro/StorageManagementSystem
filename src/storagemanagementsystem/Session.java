package storagemanagementsystem;

import storagemanagementsystem.model.User;

/** Remembers who is logged in, so panels can check the role and write logs with the username. */
public final class Session {

    private static User currentUser;

    private Session() {
    }

    public static User getUser() {
        return currentUser;
    }

    public static void setUser(User user) {
        currentUser = user;
    }
}

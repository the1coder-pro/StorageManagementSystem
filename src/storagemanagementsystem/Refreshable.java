package storagemanagementsystem;

/** A tab that reloads its data from the database when the user switches to it. */
public interface Refreshable {
    void refreshData();
}

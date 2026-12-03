package storagemanagementsystem.model;

import java.time.LocalDateTime;

/** A row of the activity_logs table. */
public record ActivityLog(int id, String username, String actionType, String details, LocalDateTime timestamp) {
}

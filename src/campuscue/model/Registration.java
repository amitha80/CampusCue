package campuscue.model;

import java.time.LocalDateTime;

/** A student's registration for an event. Cancelled ones are kept as history. */
public class Registration {

    private final String registrationId;
    private final String studentId;
    private final String eventId;
    private RegistrationStatus status;
    private final LocalDateTime registeredAt;

    public Registration(String registrationId, String studentId, String eventId,
                        RegistrationStatus status, LocalDateTime registeredAt) {
        this.registrationId = registrationId;
        this.studentId = studentId;
        this.eventId = eventId;
        this.status = status;
        this.registeredAt = registeredAt;
    }

    public boolean isActive() {
        return status == RegistrationStatus.REGISTERED;
    }

    public void cancel() {
        this.status = RegistrationStatus.CANCELLED;
    }

    public String getRegistrationId() {
        return registrationId;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getEventId() {
        return eventId;
    }

    public RegistrationStatus getStatus() {
        return status;
    }

    public LocalDateTime getRegisteredAt() {
        return registeredAt;
    }
}

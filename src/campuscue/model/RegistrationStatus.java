package campuscue.model;

public enum RegistrationStatus {
    REGISTERED, CANCELLED;

    public static RegistrationStatus fromString(String value) {
        return RegistrationStatus.valueOf(value.trim().toUpperCase());
    }
}

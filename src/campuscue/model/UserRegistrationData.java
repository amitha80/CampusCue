package campuscue.model;

/** Form data for creating an account (contract: {@code register(userData)}). */
public class UserRegistrationData {

    private final String name;
    private final String email;
    private final String password;
    private final Role role;
    private final String clubName;
    private final String interests;

    public UserRegistrationData(String name, String email, String password, Role role,
                                String clubName, String interests) {
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
        this.clubName = clubName;
        this.interests = interests;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public Role getRole() {
        return role;
    }

    public String getClubName() {
        return clubName;
    }

    public String getInterests() {
        return interests;
    }
}

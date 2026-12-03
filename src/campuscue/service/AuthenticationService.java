package campuscue.service;

import campuscue.exceptions.AuthenticationException;
import campuscue.exceptions.AuthorizationException;
import campuscue.exceptions.DataAccessException;
import campuscue.exceptions.ValidationException;
import campuscue.model.Club;
import campuscue.model.ClubRepresentative;
import campuscue.model.Role;
import campuscue.model.Student;
import campuscue.model.User;
import campuscue.model.UserRegistrationData;
import campuscue.repository.ClubRepository;
import campuscue.repository.UserRepository;
import campuscue.util.AppInfo;
import campuscue.util.PasswordUtil;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Login, logout, self-registration and password changes. Keeps track of the
 * single logged-in user of this desktop session.
 */
public class AuthenticationService {

    private final UserRepository users;
    private final ClubRepository clubs;
    private final Clock clock;
    private volatile User currentUser;

    public AuthenticationService(UserRepository users, ClubRepository clubs, Clock clock) {
        this.users = users;
        this.clubs = clubs;
        this.clock = clock;
    }

    /** UC01. Same message for unknown email and wrong password, so accounts cannot be probed. */
    public User login(String email, String password) throws AuthenticationException {
        if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new AuthenticationException("Please enter your email and password.");
        }
        Optional<User> found = users.findByEmail(email);
        if (!found.isPresent() || !PasswordUtil.verify(password, found.get().getPasswordHash())) {
            throw new AuthenticationException("Invalid email or password.");
        }
        User user = found.get();
        if (!user.isActive()) {
            if (user instanceof ClubRepresentative) {
                throw new AuthenticationException(
                        "Your club representative account is awaiting administrator approval.");
            }
            throw new AuthenticationException("This account has been deactivated. Contact an administrator.");
        }
        currentUser = user;
        return user;
    }

    public void logout() {
        currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    /**
     * Self-registration (contract {@code register(userData)}). Students are
     * active immediately; club representatives must be activated by an admin so
     * that anyone cannot publish events in a club's name. Admin accounts cannot
     * be self-registered.
     */
    public User register(UserRegistrationData data) throws ValidationException, DataAccessException {
        if (data.getRole() == Role.ADMIN) {
            throw new ValidationException("Administrator accounts cannot be self-registered.");
        }
        return createUser(data, data.getRole() == Role.STUDENT);
    }

    /** Package-level helper shared with {@link UserService} (admin-created accounts). */
    User createUser(UserRegistrationData data, boolean active) throws ValidationException, DataAccessException {
        String name = data.getName() == null ? "" : data.getName().trim();
        String email = data.getEmail() == null ? "" : data.getEmail().trim().toLowerCase();
        if (name.isEmpty()) {
            throw new ValidationException("Name is required.");
        }
        if (name.length() > 80) {
            throw new ValidationException("Name must be 80 characters or fewer.");
        }
        if (!User.isValidEmail(email)) {
            throw new ValidationException("Please enter a valid email address.");
        }
        if (!email.endsWith(AppInfo.EMAIL_DOMAIN) || email.length() == AppInfo.EMAIL_DOMAIN.length()) {
            throw new ValidationException("Please use your university email (ending " + AppInfo.EMAIL_DOMAIN + ").");
        }
        String weak = PasswordUtil.checkStrength(data.getPassword());
        if (weak != null) {
            throw new ValidationException(weak);
        }
        synchronized (users) {
            if (users.findByEmail(email).isPresent()) {
                throw new ValidationException("An account with this email already exists.");
            }
            String id = users.nextId();
            String hash = PasswordUtil.hash(data.getPassword());
            LocalDateTime now = LocalDateTime.now(clock);
            User user;
            switch (data.getRole()) {
                case STUDENT:
                    Student s = new Student(id, name, email, hash, active, now);
                    s.setInterests(data.getInterests());
                    user = s;
                    break;
                case CLUB_REP:
                    String clubName = data.getClubName() == null ? "" : data.getClubName().trim();
                    if (clubName.isEmpty()) {
                        throw new ValidationException("Please choose your club.");
                    }
                    Club club = clubs.findByName(clubName).orElseThrow(() -> new ValidationException(
                            "\"" + clubName + "\" is not an official club. Choose one from the list."));
                    user = new ClubRepresentative(id, name, email, hash, active, now, club.getClubId(), club.getName());
                    break;
                default:
                    throw new ValidationException("Unsupported role.");
            }
            return users.save(user);
        }
    }

    public void changePassword(User actor, String oldPassword, String newPassword)
            throws AuthorizationException, ValidationException, DataAccessException {
        Guard.requireUser(actor);
        if (!PasswordUtil.verify(oldPassword, actor.getPasswordHash())) {
            throw new ValidationException("Current password is incorrect.");
        }
        String weak = PasswordUtil.checkStrength(newPassword);
        if (weak != null) {
            throw new ValidationException(weak);
        }
        if (oldPassword.equals(newPassword)) {
            throw new ValidationException("New password must be different from the current one.");
        }
        String previous = actor.getPasswordHash();
        actor.setPasswordHash(PasswordUtil.hash(newPassword));
        try {
            users.save(actor);
        } catch (DataAccessException e) {
            actor.setPasswordHash(previous);
            throw e;
        }
    }

    /** Updates a student's interests (used by recommendations). */
    public void updateInterests(User actor, String interests)
            throws AuthorizationException, DataAccessException {
        Student s = Guard.requireStudent(actor);
        s.setInterests(interests);
        users.save(s);
    }
}

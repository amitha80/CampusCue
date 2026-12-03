package campuscue.service;

import campuscue.exceptions.AuthorizationException;
import campuscue.exceptions.DataAccessException;
import campuscue.exceptions.NotFoundException;
import campuscue.exceptions.ValidationException;
import campuscue.model.ClubRepresentative;
import campuscue.model.NotificationType;
import campuscue.model.Role;
import campuscue.model.User;
import campuscue.model.UserRegistrationData;
import campuscue.repository.UserRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Administrator user management (UC12) and user lookups for other components. */
public class UserService {

    private final UserRepository users;
    private final AuthenticationService authService;
    private final NotificationService notificationService;

    public UserService(UserRepository users, AuthenticationService authService,
                       NotificationService notificationService) {
        this.users = users;
        this.authService = authService;
        this.notificationService = notificationService;
    }

    public List<User> listUsers(User actor) throws AuthorizationException {
        Guard.requireUserManager(actor);
        List<User> all = users.findAll();
        all.sort(Comparator.comparing((User u) -> u.getRole().ordinal()).thenComparing(User::getName));
        return all;
    }

    public Optional<User> findById(String userId) {
        return users.findById(userId);
    }

    /** Display name of an event organiser: the club name for representatives. */
    public String organiserName(String userId) {
        Optional<User> u = users.findById(userId);
        if (!u.isPresent()) {
            return "Unknown";
        }
        if (u.get() instanceof ClubRepresentative) {
            return ((ClubRepresentative) u.get()).getClubName();
        }
        return u.get().getRole() == Role.ADMIN ? "University Administration" : u.get().getName();
    }

    /**
     * Activates or deactivates an account. An admin cannot deactivate their
     * own account, which guarantees at least one active administrator.
     */
    public void setActive(User actor, String userId, boolean active)
            throws AuthorizationException, NotFoundException, ValidationException, DataAccessException {
        Guard.requireUserManager(actor);
        User target = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found: " + userId));
        if (target.equals(actor) && !active) {
            throw new ValidationException("You cannot deactivate your own account.");
        }
        if (target.isActive() == active) {
            return;
        }
        target.setActive(active);
        try {
            users.save(target);
        } catch (DataAccessException e) {
            target.setActive(!active);
            throw e;
        }
        if (active) {
            notificationService.sendNotification(target.getUserId(), "",
                    "Your account has been activated by an administrator.", NotificationType.SYSTEM);
        }
    }

    /** Admin-created club representative accounts are active immediately. */
    public User createClubRepresentative(User actor, UserRegistrationData data)
            throws AuthorizationException, ValidationException, DataAccessException {
        Guard.requireUserManager(actor);
        if (data.getRole() != Role.CLUB_REP) {
            throw new ValidationException("Only club representative accounts can be created here.");
        }
        return authService.createUser(data, true);
    }
}

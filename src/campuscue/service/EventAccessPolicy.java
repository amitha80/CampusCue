package campuscue.service;

import campuscue.exceptions.AuthorizationException;
import campuscue.model.ClubRepresentative;
import campuscue.model.Event;
import campuscue.model.User;
import campuscue.repository.UserRepository;

import java.util.Optional;

/**
 * Single place that decides who may manage an event: edit or cancel it, see
 * its registrants and export them.
 * <ul>
 *   <li>Administrators manage every event.</li>
 *   <li>A club representative manages only the events of <b>their own club</b>, meaning events
 *       organised by any representative with the same clubId. Reps of other clubs are refused,
 *       even for public events they can see in the catalogue.</li>
 *   <li>Students never manage events.</li>
 * </ul>
 * The model's {@link User#canManageEvent(Event)} still answers the per-user question; this
 * policy widens it to the whole club, which needs the user repository and so lives in the
 * service layer.
 */
public class EventAccessPolicy {

    private final UserRepository users;

    public EventAccessPolicy(UserRepository users) {
        this.users = users;
    }

    public boolean canManage(User actor, Event event) {
        if (actor == null || event == null || !actor.isActive()) {
            return false;
        }
        if (actor.canManageEvent(event)) { // admin, or the rep who created it
            return true;
        }
        String club = clubIdOf(actor);
        return !club.isEmpty() && club.equals(organiserClubId(event));
    }

    public void requireManage(User actor, Event event, String message) throws AuthorizationException {
        if (!canManage(actor, event)) {
            throw new AuthorizationException(message);
        }
    }

    /** The clubId of the representative who organised the event, or "" for admin events. */
    public String organiserClubId(Event event) {
        Optional<User> organiser = users.findById(event.getOrganiserId());
        return organiser.isPresent() ? clubIdOf(organiser.get()) : "";
    }

    private static String clubIdOf(User user) {
        return user instanceof ClubRepresentative ? ((ClubRepresentative) user).getClubId() : "";
    }
}

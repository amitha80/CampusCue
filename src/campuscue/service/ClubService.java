package campuscue.service;

import campuscue.model.Club;
import campuscue.model.ClubRepresentative;
import campuscue.model.Event;
import campuscue.model.User;
import campuscue.repository.ClubRepository;
import campuscue.repository.UserRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Read access to the official club directory and each club's upcoming events. */
public class ClubService {

    private final ClubRepository clubs;
    private final UserRepository users;
    private final EventService eventService;

    public ClubService(ClubRepository clubs, UserRepository users, EventService eventService) {
        this.clubs = clubs;
        this.users = users;
        this.eventService = eventService;
    }

    /** All clubs: student clubs first, then professional associations, each in file order. */
    public List<Club> getClubs() {
        List<Club> list = clubs.findAll();
        list.sort(Comparator.comparing(Club::getGroup));
        return list;
    }

    public Optional<Club> findByName(String name) {
        return clubs.findByName(name);
    }

    public Optional<Club> findById(String clubId) {
        return clubs.findById(clubId);
    }

    /** The club that organises an event, if its organiser is a club representative. */
    public Optional<Club> clubOf(Event event) {
        Optional<User> organiser = users.findById(event.getOrganiserId());
        if (organiser.isPresent() && organiser.get() instanceof ClubRepresentative) {
            return clubs.findById(((ClubRepresentative) organiser.get()).getClubId());
        }
        return Optional.empty();
    }

    /** Approved, upcoming events organised by any representative of the club. */
    public List<Event> getUpcomingEvents(String clubId) {
        return eventService.getPublicEvents().stream()
                .filter(e -> clubOf(e).map(c -> c.getClubId().equals(clubId)).orElse(false))
                .collect(Collectors.toList());
    }
}

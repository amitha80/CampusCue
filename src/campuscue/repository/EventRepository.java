package campuscue.repository;

import campuscue.model.ClubEvent;
import campuscue.model.Conference;
import campuscue.model.Event;
import campuscue.model.EventFactory;
import campuscue.model.EventStatus;
import campuscue.model.Workshop;
import campuscue.util.DateTimeUtil;
import campuscue.util.FileManager;

import java.util.Arrays;
import java.util.List;

/** events.csv – the event catalogue (all three subtypes in one file). */
public class EventRepository extends CsvRepository<Event> {

    public static final String FILE = "events.csv";
    public static final String[] HEADER = {
            "eventId", "title", "description", "category", "eventType", "date", "startTime", "endTime", "venue",
            "capacity", "registrationDeadline", "status", "organiserId", "instructor", "duration", "speaker",
            "conferenceType", "clubName", "activityType", "adminNote", "createdAt"
    };

    public EventRepository(FileManager fileManager) {
        super(fileManager, FILE, HEADER, "EVT");
    }

    @Override
    protected String idOf(Event event) {
        return event.getEventId();
    }

    @Override
    protected Event fromRecord(List<String> r) {
        Event e = EventFactory.create(required(r.get(4), "eventType"), required(r.get(0), "eventId"));
        e.setTitle(required(r.get(1), "title"));
        e.setDescription(r.get(2));
        e.setCategory(r.get(3));
        e.setDate(DateTimeUtil.parseDate(r.get(5)));
        e.setStartTime(DateTimeUtil.parseTime(r.get(6)));
        e.setEndTime(DateTimeUtil.parseTime(r.get(7)));
        e.setVenue(r.get(8));
        e.setCapacity(Integer.parseInt(r.get(9).trim()));
        e.setRegistrationDeadline(DateTimeUtil.parseDateTime(r.get(10)));
        e.setStatus(EventStatus.fromString(r.get(11)));
        e.setOrganiserId(r.get(12));
        if (e instanceof Workshop) {
            ((Workshop) e).setInstructor(r.get(13));
            ((Workshop) e).setDuration(r.get(14));
        } else if (e instanceof Conference) {
            ((Conference) e).setSpeaker(r.get(15));
            ((Conference) e).setConferenceType(r.get(16));
        } else if (e instanceof ClubEvent) {
            ((ClubEvent) e).setClubName(r.get(17));
            ((ClubEvent) e).setActivityType(r.get(18));
        }
        e.setAdminNote(r.get(19));
        e.setCreatedAt(r.get(20).trim().isEmpty() ? null : DateTimeUtil.parseDateTime(r.get(20)));
        if (!e.getEndTime().isAfter(e.getStartTime())) {
            throw new IllegalArgumentException("end time is not after start time");
        }
        return e;
    }

    @Override
    protected List<String> toRecord(Event e) {
        String instructor = "", duration = "", speaker = "", confType = "", club = "", activity = "";
        if (e instanceof Workshop) {
            instructor = ((Workshop) e).getInstructor();
            duration = ((Workshop) e).getDuration();
        } else if (e instanceof Conference) {
            speaker = ((Conference) e).getSpeaker();
            confType = ((Conference) e).getConferenceType();
        } else if (e instanceof ClubEvent) {
            club = ((ClubEvent) e).getClubName();
            activity = ((ClubEvent) e).getActivityType();
        }
        return Arrays.asList(e.getEventId(), e.getTitle(), e.getDescription(), e.getCategory(),
                e.getEventType().name(), DateTimeUtil.format(e.getDate()), DateTimeUtil.format(e.getStartTime()),
                DateTimeUtil.format(e.getEndTime()), e.getVenue(), String.valueOf(e.getCapacity()),
                DateTimeUtil.format(e.getRegistrationDeadline()), e.getStatus().name(), e.getOrganiserId(),
                instructor, duration, speaker, confType, club, activity, e.getAdminNote(),
                DateTimeUtil.format(e.getCreatedAt()));
    }

    public List<Event> findByStatus(EventStatus status) {
        return findWhere(e -> e.getStatus() == status);
    }

    public List<Event> findByOrganiser(String organiserId) {
        return findWhere(e -> e.getOrganiserId().equals(organiserId));
    }
}

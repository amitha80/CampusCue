package campuscue.repository;

import campuscue.model.EventUpdate;
import campuscue.model.UpdateType;
import campuscue.util.DateTimeUtil;
import campuscue.util.FileManager;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** event_updates.csv – audit trail of every change to an event. */
public class EventUpdateRepository extends CsvRepository<EventUpdate> {

    public static final String FILE = "event_updates.csv";
    public static final String[] HEADER = {
            "updateId", "eventId", "updateType", "oldValue", "newValue", "updatedAt", "updatedBy"
    };

    public EventUpdateRepository(FileManager fileManager) {
        super(fileManager, FILE, HEADER, "UPD");
    }

    @Override
    protected String idOf(EventUpdate u) {
        return u.getUpdateId();
    }

    @Override
    protected EventUpdate fromRecord(List<String> r) {
        return new EventUpdate(required(r.get(0), "updateId"), required(r.get(1), "eventId"),
                UpdateType.fromString(r.get(2)), r.get(3), r.get(4), DateTimeUtil.parseDateTime(r.get(5)), r.get(6));
    }

    @Override
    protected List<String> toRecord(EventUpdate u) {
        return Arrays.asList(u.getUpdateId(), u.getEventId(), u.getUpdateType().name(), u.getOldValue(),
                u.getNewValue(), DateTimeUtil.format(u.getUpdatedAt()), u.getUpdatedBy());
    }

    public List<EventUpdate> findByEvent(String eventId) {
        List<EventUpdate> list = findWhere(u -> u.getEventId().equals(eventId));
        list.sort(Comparator.comparing(EventUpdate::getUpdatedAt));
        return list;
    }
}

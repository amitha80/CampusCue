package campuscue.repository;

import campuscue.model.Registration;
import campuscue.model.RegistrationStatus;
import campuscue.util.DateTimeUtil;
import campuscue.util.FileManager;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** registrations.csv – registration history, including cancelled ones. */
public class RegistrationRepository extends CsvRepository<Registration> {

    public static final String FILE = "registrations.csv";
    public static final String[] HEADER = {"registrationId", "studentId", "eventId", "status", "registeredAt"};

    public RegistrationRepository(FileManager fileManager) {
        super(fileManager, FILE, HEADER, "REG");
    }

    @Override
    protected String idOf(Registration r) {
        return r.getRegistrationId();
    }

    @Override
    protected Registration fromRecord(List<String> r) {
        return new Registration(required(r.get(0), "registrationId"), required(r.get(1), "studentId"),
                required(r.get(2), "eventId"), RegistrationStatus.fromString(r.get(3)),
                DateTimeUtil.parseDateTime(r.get(4)));
    }

    @Override
    protected List<String> toRecord(Registration r) {
        return Arrays.asList(r.getRegistrationId(), r.getStudentId(), r.getEventId(), r.getStatus().name(),
                DateTimeUtil.format(r.getRegisteredAt()));
    }

    public Optional<Registration> findActive(String studentId, String eventId) {
        return findWhere(r -> r.isActive() && r.getStudentId().equals(studentId) && r.getEventId().equals(eventId))
                .stream().findFirst();
    }

    public List<Registration> findByStudent(String studentId) {
        return findWhere(r -> r.getStudentId().equals(studentId));
    }

    public List<Registration> findActiveByStudent(String studentId) {
        return findWhere(r -> r.isActive() && r.getStudentId().equals(studentId));
    }

    public List<Registration> findActiveByEvent(String eventId) {
        return findWhere(r -> r.isActive() && r.getEventId().equals(eventId));
    }

    /** Seats taken: only active registrations count (integrity rule 6.2). */
    public int countActive(String eventId) {
        return findActiveByEvent(eventId).size();
    }

    /** eventId -> active registration count, computed in one pass (HashMap indexing). */
    public synchronized Map<String, Integer> countActiveByEvent() {
        Map<String, Integer> counts = new HashMap<>();
        for (Registration r : findAll()) {
            if (r.isActive()) {
                counts.merge(r.getEventId(), 1, Integer::sum);
            }
        }
        return counts;
    }
}

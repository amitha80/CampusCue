package campuscue.repository;

import campuscue.model.Admin;
import campuscue.model.ClubRepresentative;
import campuscue.model.Role;
import campuscue.model.Student;
import campuscue.model.User;
import campuscue.util.DateTimeUtil;
import campuscue.util.FileManager;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** users.csv – all accounts of every role. */
public class UserRepository extends CsvRepository<User> {

    public static final String FILE = "users.csv";
    public static final String[] HEADER = {
            "userId", "name", "email", "passwordHash", "role", "clubId", "clubName", "interests", "active", "createdAt"
    };

    public UserRepository(FileManager fileManager) {
        super(fileManager, FILE, HEADER, "USR");
    }

    @Override
    protected String idOf(User user) {
        return user.getUserId();
    }

    @Override
    protected User fromRecord(List<String> r) {
        String id = required(r.get(0), "userId");
        String name = r.get(1);
        String email = r.get(2);
        String hash = r.get(3);
        Role role = Role.fromString(required(r.get(4), "role"));
        boolean active = bool(r.get(8));
        LocalDateTime created = r.get(9).trim().isEmpty() ? null : DateTimeUtil.parseDateTime(r.get(9));
        switch (role) {
            case STUDENT:
                Student s = new Student(id, name, email, hash, active, created);
                s.setInterests(r.get(7));
                return s;
            case CLUB_REP:
                return new ClubRepresentative(id, name, email, hash, active, created, r.get(5), r.get(6));
            case ADMIN:
                return new Admin(id, name, email, hash, active, created);
            default:
                throw new IllegalArgumentException("unknown role " + role);
        }
    }

    @Override
    protected List<String> toRecord(User u) {
        String clubId = "";
        String clubName = "";
        String interests = "";
        if (u instanceof ClubRepresentative) {
            clubId = ((ClubRepresentative) u).getClubId();
            clubName = ((ClubRepresentative) u).getClubName();
        } else if (u instanceof Student) {
            interests = ((Student) u).getInterestsAsString();
        }
        return Arrays.asList(u.getUserId(), u.getName(), u.getEmail(), u.getPasswordHash(), u.getRole().name(),
                clubId, clubName, interests, String.valueOf(u.isActive()), DateTimeUtil.format(u.getCreatedAt()));
    }

    public synchronized Optional<User> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        String key = email.trim().toLowerCase();
        return findWhere(u -> u.getEmail().equals(key)).stream().findFirst();
    }

    public List<User> findByRole(Role role) {
        return findWhere(u -> u.getRole() == role);
    }
}

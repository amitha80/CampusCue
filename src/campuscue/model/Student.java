package campuscue.model;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * A student who discovers, bookmarks and registers for events. Interests drive
 * the interest-based recommendation strategy.
 */
public class Student extends User {

    private final Set<String> interests = new LinkedHashSet<>();

    public Student(String userId, String name, String email, String passwordHash,
                   boolean active, LocalDateTime createdAt) {
        super(userId, name, email, passwordHash, active, createdAt);
    }

    @Override
    public Role getRole() {
        return Role.STUDENT;
    }

    @Override
    public String displayDashboard() {
        return "Welcome back, " + getName() + "! Discover events, track registrations and never miss a moment.";
    }

    public Set<String> getInterests() {
        return Collections.unmodifiableSet(interests);
    }

    /** Replaces the interests from a free-text list separated by ';' or ','. */
    public void setInterests(String raw) {
        interests.clear();
        if (raw == null) {
            return;
        }
        for (String part : raw.split("[;,]")) {
            String tag = part.trim().toLowerCase();
            if (!tag.isEmpty()) {
                interests.add(tag);
            }
        }
    }

    /** Interests as stored in CSV, e.g. {@code ai;music;sports}. */
    public String getInterestsAsString() {
        return String.join(";", interests);
    }
}

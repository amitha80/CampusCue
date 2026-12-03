package campuscue.interfaces;

import campuscue.model.Event;
import campuscue.model.Student;

import java.util.List;
import java.util.Map;

/**
 * Strategy pattern (blueprint 5.7): interchangeable recommendation algorithms.
 */
public interface EventRecommendationStrategy {

    /** Short label shown in the GUI, e.g. "For you". */
    String getName();

    /**
     * @param student            the student to recommend for
     * @param candidates         approved, upcoming events the student has not yet registered for or saved
     * @param registrationCounts active registrations per eventId (for popularity)
     * @param limit              maximum number of results
     */
    List<Event> recommend(Student student, List<Event> candidates,
                          Map<String, Integer> registrationCounts, int limit);
}

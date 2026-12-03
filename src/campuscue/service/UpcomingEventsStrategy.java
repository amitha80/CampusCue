package campuscue.service;

import campuscue.interfaces.EventRecommendationStrategy;
import campuscue.model.Event;
import campuscue.model.Student;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Recommends the events happening soonest. */
public class UpcomingEventsStrategy implements EventRecommendationStrategy {

    @Override
    public String getName() {
        return "Happening soon";
    }

    @Override
    public List<Event> recommend(Student student, List<Event> candidates,
                                 Map<String, Integer> registrationCounts, int limit) {
        List<Event> sorted = new ArrayList<>(candidates);
        sorted.sort(Comparator.comparing(Event::getStartDateTime));
        return sorted.subList(0, Math.min(limit, sorted.size()));
    }
}

package campuscue.service;

import campuscue.interfaces.EventRecommendationStrategy;
import campuscue.model.Event;
import campuscue.model.Student;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Scores events by how many of the student's interests appear in the title,
 * category or description. Ties go to the sooner event. If fewer matches than
 * {@code limit} exist, the list is topped up with the soonest events.
 */
public class InterestBasedStrategy implements EventRecommendationStrategy {

    @Override
    public String getName() {
        return "For you";
    }

    @Override
    public List<Event> recommend(Student student, List<Event> candidates,
                                 Map<String, Integer> registrationCounts, int limit) {
        Map<Event, Integer> scores = new HashMap<>();
        for (Event e : candidates) {
            String text = (e.getTitle() + " " + e.getCategory() + " " + e.getDescription()).toLowerCase();
            int score = 0;
            for (String interest : student.getInterests()) {
                if (text.contains(interest)) {
                    score += e.getCategory().equalsIgnoreCase(interest) ? 2 : 1;
                }
            }
            scores.put(e, score);
        }
        List<Event> sorted = new ArrayList<>(candidates);
        sorted.sort(Comparator.comparing((Event e) -> -scores.get(e)).thenComparing(Event::getStartDateTime));
        return sorted.subList(0, Math.min(limit, sorted.size()));
    }
}

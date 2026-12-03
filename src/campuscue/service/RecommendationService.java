package campuscue.service;

import campuscue.interfaces.EventRecommendationStrategy;
import campuscue.model.Event;
import campuscue.model.Student;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * F14 – recommends events through a pluggable {@link EventRecommendationStrategy}
 * (Strategy pattern). Events the student already registered for or saved are excluded.
 */
public class RecommendationService {

    private final EventService eventService;
    private final RegistrationService registrationService;
    private final BookmarkService bookmarkService;
    private final List<EventRecommendationStrategy> strategies;
    private volatile EventRecommendationStrategy strategy;

    public RecommendationService(EventService eventService, RegistrationService registrationService,
                                 BookmarkService bookmarkService) {
        this.eventService = eventService;
        this.registrationService = registrationService;
        this.bookmarkService = bookmarkService;
        this.strategies = Collections.unmodifiableList(Arrays.asList(
                new InterestBasedStrategy(), new UpcomingEventsStrategy(), new PopularEventsStrategy()));
        this.strategy = strategies.get(0);
    }

    public List<EventRecommendationStrategy> getAvailableStrategies() {
        return strategies;
    }

    public EventRecommendationStrategy getStrategy() {
        return strategy;
    }

    public void setStrategy(EventRecommendationStrategy strategy) {
        this.strategy = Objects.requireNonNull(strategy);
    }

    public List<Event> recommend(Student student, int limit) {
        List<Event> candidates = new ArrayList<>();
        for (Event e : eventService.getPublicEvents()) {
            if (!registrationService.isRegistered(student.getUserId(), e.getEventId())
                    && !bookmarkService.isBookmarked(student.getUserId(), e.getEventId())) {
                candidates.add(e);
            }
        }
        return strategy.recommend(student, candidates, registrationService.getRegistrationCounts(), limit);
    }
}

package campuscue.model;

import java.time.LocalDate;

/**
 * Filter values for the event catalogue (keyword, category, type, organiser and
 * date range). {@code null}/empty values mean "any". Built fluently:
 * {@code new SearchCriteria().keyword("ai").category("Technical")}.
 */
public class SearchCriteria {

    private String keyword;
    private String category;
    private EventType eventType;
    private String organiser;
    private LocalDate fromDate;
    private LocalDate toDate;

    public SearchCriteria keyword(String keyword) {
        this.keyword = keyword;
        return this;
    }

    public SearchCriteria category(String category) {
        this.category = category;
        return this;
    }

    public SearchCriteria eventType(EventType eventType) {
        this.eventType = eventType;
        return this;
    }

    public SearchCriteria organiser(String organiser) {
        this.organiser = organiser;
        return this;
    }

    public SearchCriteria dateRange(LocalDate from, LocalDate to) {
        this.fromDate = from;
        this.toDate = to;
        return this;
    }

    public String getKeyword() {
        return keyword;
    }

    public String getCategory() {
        return category;
    }

    public EventType getEventType() {
        return eventType;
    }

    public String getOrganiser() {
        return organiser;
    }

    public LocalDate getFromDate() {
        return fromDate;
    }

    public LocalDate getToDate() {
        return toDate;
    }
}

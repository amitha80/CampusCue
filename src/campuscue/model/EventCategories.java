package campuscue.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The fixed list of event categories shown in combo boxes and filters (one per kind of campus club). */
public final class EventCategories {

    public static final List<String> ALL = Collections.unmodifiableList(Arrays.asList(
            "Technical", "Science", "Academic", "Career", "Entrepreneurship", "Finance",
            "Cultural", "Music", "Dance", "Drama", "Arts", "Design", "Photography", "Literary",
            "Quiz", "Fashion", "Sports", "Gaming", "Social", "Other"));

    private EventCategories() {
    }

    public static boolean isValid(String category) {
        return category != null && ALL.contains(category);
    }
}

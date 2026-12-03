package campuscue.repository;

import campuscue.model.Bookmark;
import campuscue.util.DateTimeUtil;
import campuscue.util.FileManager;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** bookmarks.csv – saved events. */
public class BookmarkRepository extends CsvRepository<Bookmark> {

    public static final String FILE = "bookmarks.csv";
    public static final String[] HEADER = {"bookmarkId", "studentId", "eventId", "bookmarkedAt"};

    public BookmarkRepository(FileManager fileManager) {
        super(fileManager, FILE, HEADER, "BMK");
    }

    @Override
    protected String idOf(Bookmark b) {
        return b.getBookmarkId();
    }

    @Override
    protected Bookmark fromRecord(List<String> r) {
        return new Bookmark(required(r.get(0), "bookmarkId"), required(r.get(1), "studentId"),
                required(r.get(2), "eventId"), DateTimeUtil.parseDateTime(r.get(3)));
    }

    @Override
    protected List<String> toRecord(Bookmark b) {
        return Arrays.asList(b.getBookmarkId(), b.getStudentId(), b.getEventId(),
                DateTimeUtil.format(b.getBookmarkedAt()));
    }

    public Optional<Bookmark> find(String studentId, String eventId) {
        return findWhere(b -> b.getStudentId().equals(studentId) && b.getEventId().equals(eventId))
                .stream().findFirst();
    }

    public List<Bookmark> findByStudent(String studentId) {
        return findWhere(b -> b.getStudentId().equals(studentId));
    }

    public List<Bookmark> findByEvent(String eventId) {
        return findWhere(b -> b.getEventId().equals(eventId));
    }
}

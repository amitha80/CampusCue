package campuscue.repository;

import campuscue.model.Club;
import campuscue.model.ClubGroup;
import campuscue.util.FileManager;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** clubs.csv – the official list of university clubs and associations. */
public class ClubRepository extends CsvRepository<Club> {

    public static final String FILE = "clubs.csv";
    public static final String[] HEADER = {"clubId", "name", "group", "category", "description"};

    public ClubRepository(FileManager fileManager) {
        super(fileManager, FILE, HEADER, "CLB");
    }

    @Override
    protected String idOf(Club c) {
        return c.getClubId();
    }

    @Override
    protected Club fromRecord(List<String> r) {
        return new Club(required(r.get(0), "clubId"), required(r.get(1), "name"),
                ClubGroup.valueOf(required(r.get(2), "group")), r.get(3), r.get(4));
    }

    @Override
    protected List<String> toRecord(Club c) {
        return Arrays.asList(c.getClubId(), c.getName(), c.getGroup().name(), c.getCategory(), c.getDescription());
    }

    public Optional<Club> findByName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        String n = name.trim();
        return findWhere(c -> c.getName().equalsIgnoreCase(n)).stream().findFirst();
    }
}

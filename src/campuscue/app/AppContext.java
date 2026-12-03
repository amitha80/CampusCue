package campuscue.app;

import campuscue.exceptions.DataAccessException;
import campuscue.repository.BookmarkRepository;
import campuscue.repository.ClubRepository;
import campuscue.repository.CsvRepository;
import campuscue.repository.EventRepository;
import campuscue.repository.EventUpdateRepository;
import campuscue.repository.NotificationRepository;
import campuscue.repository.RegistrationRepository;
import campuscue.repository.ReminderRepository;
import campuscue.repository.UserRepository;
import campuscue.service.AuthenticationService;
import campuscue.service.BookmarkService;
import campuscue.service.CalendarService;
import campuscue.service.ClubService;
import campuscue.service.EventAccessPolicy;
import campuscue.service.EventService;
import campuscue.service.ExportService;
import campuscue.service.NotificationService;
import campuscue.service.RecommendationService;
import campuscue.service.RegistrationService;
import campuscue.service.ReminderService;
import campuscue.service.UserService;
import campuscue.util.FileManager;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Composition root: builds every repository and service once and wires them
 * together through constructor injection (no global static state). The GUI
 * receives this object and asks it for the services it needs.
 */
public class AppContext {

    private final FileManager fileManager;
    private final Clock clock;

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final BookmarkRepository bookmarkRepository;
    private final ReminderRepository reminderRepository;
    private final NotificationRepository notificationRepository;
    private final EventUpdateRepository eventUpdateRepository;
    private final ClubRepository clubRepository;

    private final AuthenticationService authService;
    private final NotificationService notificationService;
    private final UserService userService;
    private final EventService eventService;
    private final RegistrationService registrationService;
    private final BookmarkService bookmarkService;
    private final CalendarService calendarService;
    private final ReminderService reminderService;
    private final RecommendationService recommendationService;
    private final ExportService exportService;
    private final ClubService clubService;

    private final List<String> loadWarnings = new ArrayList<>();

    private AppContext(Path dataDir, Clock clock) throws DataAccessException {
        this.clock = clock;
        this.fileManager = new FileManager(dataDir);
        try {
            fileManager.ensureDirectories();
        } catch (IOException e) {
            throw new DataAccessException("Cannot create data folder " + dataDir + ": " + e.getMessage(), e);
        }

        userRepository = new UserRepository(fileManager);
        eventRepository = new EventRepository(fileManager);
        registrationRepository = new RegistrationRepository(fileManager);
        bookmarkRepository = new BookmarkRepository(fileManager);
        reminderRepository = new ReminderRepository(fileManager);
        notificationRepository = new NotificationRepository(fileManager);
        eventUpdateRepository = new EventUpdateRepository(fileManager);
        clubRepository = new ClubRepository(fileManager);
        for (CsvRepository<?> repo : repositories()) {
            repo.load();
            loadWarnings.addAll(repo.getLoadWarnings());
        }

        authService = new AuthenticationService(userRepository, clubRepository, clock);
        notificationService = new NotificationService(notificationRepository, userRepository,
                registrationRepository, bookmarkRepository, clock);
        userService = new UserService(userRepository, authService, notificationService);
        EventAccessPolicy access = new EventAccessPolicy(userRepository);
        eventService = new EventService(eventRepository, eventUpdateRepository, registrationRepository,
                userService, access, clock);
        registrationService = new RegistrationService(registrationRepository, eventRepository, userRepository,
                access, clock);
        bookmarkService = new BookmarkService(bookmarkRepository, eventRepository, clock);
        calendarService = new CalendarService(registrationRepository, bookmarkRepository, eventRepository);
        reminderService = new ReminderService(reminderRepository, eventRepository, bookmarkRepository,
                registrationRepository, notificationService, clock);
        recommendationService = new RecommendationService(eventService, registrationService, bookmarkService);
        exportService = new ExportService(fileManager, eventService);
        clubService = new ClubService(clubRepository, userRepository, eventService);

        // Observer wiring: event changes flow to notifications and reminders
        eventService.addListener(notificationService);
        eventService.addListener(reminderService);
    }

    public static AppContext create(Path dataDir, Clock clock) throws DataAccessException {
        return new AppContext(dataDir, clock);
    }

    public static AppContext create(Path dataDir) throws DataAccessException {
        return create(dataDir, Clock.systemDefaultZone());
    }

    private List<CsvRepository<?>> repositories() {
        return Arrays.<CsvRepository<?>>asList(clubRepository, userRepository, eventRepository,
                registrationRepository, bookmarkRepository, reminderRepository, notificationRepository,
                eventUpdateRepository);
    }

    /** Stops background threads; called when the window closes. */
    public void shutdown() {
        reminderService.shutdown();
    }

    public List<String> getLoadWarnings() {
        return new ArrayList<>(loadWarnings);
    }

    public FileManager getFileManager() {
        return fileManager;
    }

    public Clock getClock() {
        return clock;
    }

    // repositories are exposed only for the seeder and tests
    UserRepository users() {
        return userRepository;
    }

    EventRepository events() {
        return eventRepository;
    }

    RegistrationRepository registrations() {
        return registrationRepository;
    }

    BookmarkRepository bookmarks() {
        return bookmarkRepository;
    }

    ReminderRepository reminders() {
        return reminderRepository;
    }

    NotificationRepository notifications() {
        return notificationRepository;
    }

    ClubRepository clubs() {
        return clubRepository;
    }

    public ClubService getClubService() {
        return clubService;
    }

    public AuthenticationService getAuthService() {
        return authService;
    }

    public NotificationService getNotificationService() {
        return notificationService;
    }

    public UserService getUserService() {
        return userService;
    }

    public EventService getEventService() {
        return eventService;
    }

    public RegistrationService getRegistrationService() {
        return registrationService;
    }

    public BookmarkService getBookmarkService() {
        return bookmarkService;
    }

    public CalendarService getCalendarService() {
        return calendarService;
    }

    public ReminderService getReminderService() {
        return reminderService;
    }

    public RecommendationService getRecommendationService() {
        return recommendationService;
    }

    public ExportService getExportService() {
        return exportService;
    }
}

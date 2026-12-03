package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.Event;
import campuscue.model.User;
import campuscue.util.DateTimeUtil;

import java.awt.Component;
import java.util.List;

/** Student actions shared by several screens. */
final class StudentActions {

    private StudentActions() {
    }

    /**
     * Registers after warning about clashes with already-registered events (F13).
     *
     * @return true if the registration succeeded
     */
    static boolean register(Component parent, AppContext ctx, User student, Event event) {
        try {
            List<Event> clashes = ctx.getCalendarService().findConflictsWith(student.getUserId(), event.getEventId());
            if (!clashes.isEmpty()) {
                StringBuilder sb = new StringBuilder("This event overlaps with events you are registered for:\n\n");
                for (Event c : clashes) {
                    sb.append("• ").append(c.getTitle()).append(" (").append(DateTimeUtil.format(c.getStartTime()))
                            .append("–").append(DateTimeUtil.format(c.getEndTime())).append(")\n");
                }
                sb.append("\nRegister anyway?");
                if (!UIStyle.confirm(parent, sb.toString())) {
                    return false;
                }
            }
        } catch (Exception e) {
            UIStyle.showError(parent, e);
            return false;
        }
        return UIStyle.attempt(parent, () -> ctx.getRegistrationService().register(student, event.getEventId()),
                "You are registered for \"" + event.getTitle() + "\".");
    }
}

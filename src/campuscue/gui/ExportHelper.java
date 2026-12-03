package campuscue.gui;

import campuscue.app.AppContext;
import campuscue.model.Event;

import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.io.File;
import java.nio.file.Path;
import java.util.List;

/** File-chooser front end for {@code ExportService} (F16). */
final class ExportHelper {

    private ExportHelper() {
    }

    static void exportIcs(Component parent, AppContext ctx, List<Event> events, String defaultName) {
        if (events.isEmpty()) {
            UIStyle.showInfo(parent, "There are no events to export.");
            return;
        }
        Path target = choose(parent, defaultName + ".ics", "iCalendar file (*.ics)", "ics");
        if (target != null) {
            UIStyle.attempt(parent, () -> ctx.getExportService().exportIcs(events, target),
                    "Exported " + events.size() + " event(s) to\n" + target
                            + "\n\nOpen it with Outlook, Google Calendar or Apple Calendar.");
        }
    }

    static void exportCsv(Component parent, AppContext ctx, List<Event> events, String defaultName) {
        if (events.isEmpty()) {
            UIStyle.showInfo(parent, "There are no events to export.");
            return;
        }
        Path target = choose(parent, defaultName + ".csv", "CSV spreadsheet (*.csv)", "csv");
        if (target != null) {
            UIStyle.attempt(parent, () -> ctx.getExportService().exportCsv(events, target),
                    "Exported " + events.size() + " event(s) to\n" + target);
        }
    }

    private static Path choose(Component parent, String defaultName, String description, String ext) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export events");
        chooser.setFileFilter(new FileNameExtensionFilter(description, ext));
        chooser.setSelectedFile(new File(defaultName));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File f = chooser.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith("." + ext)) {
            f = new File(f.getParentFile(), f.getName() + "." + ext);
        }
        if (f.exists() && !UIStyle.confirm(parent, f.getName() + " already exists. Replace it?")) {
            return null;
        }
        return f.toPath();
    }
}

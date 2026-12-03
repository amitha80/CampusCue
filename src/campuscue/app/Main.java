package campuscue.app;

import campuscue.exceptions.DataAccessException;
import campuscue.gui.UIStyle;
import campuscue.util.FileManager;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Entry point. Optional argument: {@code --data <folder>} to choose the data
 * directory (otherwise see {@link FileManager#resolveDefaultDataDir()}).
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        Path dataDir = FileManager.resolveDefaultDataDir();
        for (int i = 0; i < args.length - 1; i++) {
            if ("--data".equals(args[i])) {
                dataDir = Paths.get(args[i + 1]);
            }
        }
        final Path dir = dataDir;
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // default look and feel is fine
        }
        // All Swing work starts on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> launch(dir));
    }

    private static void launch(Path dataDir) {
        AppContext context;
        boolean seeded;
        try {
            context = AppContext.create(dataDir);
            seeded = DataSeeder.seedIfEmpty(context);
            DataSeeder.seedDemoActivity(context);
        } catch (DataAccessException e) {
            JOptionPane.showMessageDialog(null, "CampusCue could not open its data folder:\n" + dataDir
                    + "\n\n" + e.getMessage(), "CampusCue – startup error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return;
        }
        final AppContext ctx = context;
        Runtime.getRuntime().addShutdownHook(new Thread(ctx::shutdown, "campuscue-shutdown"));
        UIManagerDefaults.apply();
        new AppController(ctx).start(seeded);
    }

    /** Global font/colour defaults so dialogs match the app style. */
    private static final class UIManagerDefaults {
        static void apply() {
            UIManager.put("OptionPane.messageFont", UIStyle.BODY);
            UIManager.put("OptionPane.buttonFont", UIStyle.BODY);
            UIManager.put("Label.font", UIStyle.BODY);
            UIManager.put("TextField.font", UIStyle.BODY);
            UIManager.put("PasswordField.font", UIStyle.BODY);
            UIManager.put("ComboBox.font", UIStyle.BODY);
            UIManager.put("TextArea.font", UIStyle.BODY);
            UIManager.put("CheckBox.font", UIStyle.BODY);
            UIManager.put("RadioButton.font", UIStyle.BODY);
            UIManager.put("List.font", UIStyle.BODY);
        }
    }
}

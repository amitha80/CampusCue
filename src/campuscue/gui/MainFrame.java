package campuscue.gui;

import campuscue.app.AppController;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.WindowConstants;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * The single application window. Screens (login, register, dashboards) are
 * swapped in as the content pane (blueprint 9.1).
 */
public class MainFrame extends JFrame {

    private final AppController controller;

    public MainFrame(AppController controller) {
        super("CampusCue");
        this.controller = controller;
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                controller.exit();
            }
        });
        setMinimumSize(new Dimension(1100, 700));
        setSize(1280, 800);
        setLocationRelativeTo(null);
        getContentPane().setBackground(UIStyle.BACKGROUND);
    }

    public void setScreen(JComponent screen, String subtitle) {
        // every screen sits under the yellow / blue / red band
        javax.swing.JPanel root = new javax.swing.JPanel(new java.awt.BorderLayout());
        root.add(UIStyle.stripe(), java.awt.BorderLayout.NORTH);
        root.add(screen, java.awt.BorderLayout.CENTER);
        setContentPane(root);
        setTitle("CampusCue – " + subtitle);
        revalidate();
        repaint();
    }

    public AppController getController() {
        return controller;
    }
}

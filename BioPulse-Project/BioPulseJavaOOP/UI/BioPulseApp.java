package ui;

import controller.BioPulseController;
import service.ReportStorageService;
import util.BenchmarkRunner;

import javax.swing.*;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.List;

/**
 * Application entry point.
 *   java -cp bin ui.BioPulseApp              -> Swing GUI (default)
 *   java -cp bin ui.BioPulseApp --console    -> text menu
 *   java -cp bin ui.BioPulseApp --benchmark  -> performance experiments (report data)
 */
public class BioPulseApp {
    public static final int PORT = 5000;

    public static void main(String[] args) {
        List<String> a = Arrays.asList(args);
        if (a.contains("--benchmark")) { BenchmarkRunner.runAll(); return; }

        BioPulseController controller = new BioPulseController(PORT, new ReportStorageService());
        controller.start();
        Runtime.getRuntime().addShutdownHook(new Thread(controller::shutdown));

        if (a.contains("--console") || GraphicsEnvironment.isHeadless()) {
            new ConsoleView(controller).run();
            System.exit(0);
        } else {
            SwingUtilities.invokeLater(() -> {
                try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); }
                catch (Exception ignored) {}
                new DashboardFrame(controller).setVisible(true);
            });
        }
    }
}

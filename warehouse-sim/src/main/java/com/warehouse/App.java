
package com.warehouse;

import com.warehouse.ui.MainWindow;
import javax.swing.SwingUtilities;

public class App {
    public static void main(String[] args) {
        // Enable hardware acceleration for smoother UI
        System.setProperty("sun.java2d.opengl", "true");

        if (args.length > 0 && "--optimize".equals(args[0])) {
            OptimizerRunner.main(args);
            return;
        }

        // Launch UI
        SwingUtilities.invokeLater(MainWindow::new);
    }
}
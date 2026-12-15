package com.warehouse;

import com.warehouse.ui.MainWindow;
import javax.swing.SwingUtilities;

public class App {
    public static void main(String[] args) {
        if (args.length > 0 && "--optimize".equals(args[0])) {
            OptimizerRunner.main(args);
            return;
        }

        // Launch Swing UI on Event Dispatch Thread (portable across macOS, Windows, Linux)
        SwingUtilities.invokeLater(MainWindow::new);
    }
}


package com.amazonia;
import com.amazonia.ui.MainWindow;
import javax.swing.SwingUtilities;

public class App {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(MainWindow::new);
    }
}
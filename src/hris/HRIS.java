package hris;

import hris.ui.AppTheme;
import hris.ui.LoginFrame;
import javax.swing.SwingUtilities;

public class HRIS {
    public static void main(String[] args) {
        AppTheme.install();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}

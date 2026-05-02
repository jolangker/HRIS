package hris;

import javax.swing.*;

public class HRIS {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            new HRISDashboard().setVisible(true);
        });
    }
}

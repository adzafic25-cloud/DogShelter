package pawpal;

import com.mongodb.MongoException;

import javax.swing.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(() -> {
            try {
                JFrame frame = new JFrame("PawPal Kartoteka");
                frame.setContentPane(new DogShelterForm().getMainPanel());
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                frame.addWindowListener(new WindowAdapter() {
                    @Override
                    public void windowClosing(WindowEvent e) {
                        MongoDBConnection.close();
                    }
                });
                frame.setSize(850, 520);
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);
            } catch (MongoException ex) {
                MongoDBConnection.close();
                JOptionPane.showMessageDialog(null,
                        "Nije moguće povezati se s MongoDB bazom: " + ex.getMessage(),
                        "Greška", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}

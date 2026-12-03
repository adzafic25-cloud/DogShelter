package pawpal;

import com.intellij.uiDesigner.core.GridConstraints;
import com.intellij.uiDesigner.core.GridLayoutManager;
import com.mongodb.MongoException;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;


public class DogShelterForm {
    private JPanel mainPanel;
    private JPanel inputPanel;
    private JPanel buttonPanel;
    private JTextField nameField;
    private JTextField ageField;
    private JTextField breedField;
    private JComboBox<String> statusCombo;
    private JComboBox<String> sizeCombo;
    private JButton addButton;
    private JButton updateButton;
    private JButton deleteButton;
    private JButton adoptButton;
    private JButton exportButton;
    private JTable dogTable;

    private final DogManager manager;
    private final DefaultTableModel tableModel;
    private ArrayList<Dog> dogs = new ArrayList<>();
    private Dog selectedDog;

    public DogShelterForm() {
        manager = new DogManager();

        statusCombo.setModel(new DefaultComboBoxModel<>(Dog.STATUSES));
        sizeCombo.setModel(new DefaultComboBoxModel<>(Dog.SIZES));

        tableModel = new DefaultTableModel(
                new String[]{"Ime", "Dob", "Pasmina", "Status", "Veličina"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        dogTable.setModel(tableModel);
        dogTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        dogTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedDog();
            }
        });

        addButton.addActionListener(e -> addDog());
        updateButton.addActionListener(e -> updateDog());
        deleteButton.addActionListener(e -> deleteDog());
        adoptButton.addActionListener(e -> adoptDog());
        exportButton.addActionListener(e -> exportReport());

        manager.addInitialDogsIfNeeded();
        loadDataIntoTable();
    }

    private void loadDataIntoTable() {
        dogs = manager.getAllDogs();
        tableModel.setRowCount(0);
        for (Dog dog : dogs) {
            tableModel.addRow(new Object[]{
                    dog.getName(), dog.getAge(), dog.getBreed(), dog.getStatus(), dog.getSize()
            });
        }
        selectedDog = null;
    }

    private void loadSelectedDog() {
        int row = dogTable.getSelectedRow();
        if (row < 0 || row >= dogs.size()) {
            selectedDog = null;
            return;
        }
        selectedDog = dogs.get(row);
        nameField.setText(selectedDog.getName());
        ageField.setText(String.valueOf(selectedDog.getAge()));
        breedField.setText(selectedDog.getBreed());
        statusCombo.setSelectedItem(selectedDog.getStatus());
        sizeCombo.setSelectedItem(selectedDog.getSize());
    }


    private Dog readDogFields(String dogId) {
        String name = nameField.getText().trim();
        String ageText = ageField.getText().trim();
        String breed = breedField.getText().trim();

        if (name.isEmpty() || ageText.isEmpty() || breed.isEmpty()) {
            showMessage("Unesite ime, dob i pasminu psa.");
            return null;
        }

        int age;
        try {
            age = Integer.parseInt(ageText);
        } catch (NumberFormatException ex) {
            showMessage("Dob mora biti cijeli broj.");
            return null;
        }
        if (age < 0) {
            showMessage("Dob ne može biti negativna.");
            return null;
        }

        if (hasDuplicateName(name, dogId)) {
            showMessage("Pas s tim imenom već postoji u skloništu.");
            return null;
        }

        return new Dog(dogId, name, age, breed,
                (String) statusCombo.getSelectedItem(),
                (String) sizeCombo.getSelectedItem());
    }

    private boolean hasDuplicateName(String name, String excludedId) {
        for (Dog dog : dogs) {
            if (!dog.getId().equals(excludedId) && dog.getName().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    private void addDog() {
        Dog dog = readDogFields(null);
        if (dog == null) {
            return;
        }
        try {
            manager.addDog(dog);
            loadDataIntoTable();
            clearFields();
            showMessage("Pas je uspješno upisan.");
        } catch (MongoException ex) {
            showDatabaseError(ex);
        }
    }

    private void updateDog() {
        if (!requireSelectedDog()) {
            return;
        }
        Dog dog = readDogFields(selectedDog.getId());
        if (dog == null) {
            return;
        }
        try {
            boolean found = manager.updateDog(dog);
            loadDataIntoTable();
            clearFields();
            showMessage(found ? "Karton je uspješno ažuriran." : "Karton nije pronađen.");
        } catch (MongoException ex) {
            showDatabaseError(ex);
        }
    }

    private void deleteDog() {
        if (!requireSelectedDog()) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(mainPanel,
                "Jeste li sigurni da želite izbrisati ovaj karton?",
                "Potvrda brisanja", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            boolean deleted = manager.deleteDog(selectedDog);
            loadDataIntoTable();
            clearFields();
            showMessage(deleted ? "Karton je uspješno izbrisan." : "Karton nije pronađen.");
        } catch (MongoException ex) {
            showDatabaseError(ex);
        }
    }

    private void adoptDog() {
        if (!requireSelectedDog()) {
            return;
        }
        if (Dog.STATUS_UDOMLJEN.equals(selectedDog.getStatus())) {
            showMessage("Pas je već udomljen.");
            return;
        }
        int answer = JOptionPane.showConfirmDialog(mainPanel,
                "Potvrđujete li udomljenje psa " + selectedDog.getName() + "?",
                "Potvrda udomljenja", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            boolean found = manager.adoptDog(selectedDog);
            loadDataIntoTable();
            clearFields();
            showMessage(found ? "Pas je uspješno udomljen." : "Karton nije pronađen.");
        } catch (MongoException ex) {
            showDatabaseError(ex);
        }
    }

    private void exportReport() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Spremi izvještaj");
        chooser.setSelectedFile(new File("pawpal-izvjestaj.txt"));
        chooser.setFileFilter(new FileNameExtensionFilter("Tekstualna datoteka (*.txt)", "txt"));
        if (chooser.showSaveDialog(mainPanel) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path filePath = chooser.getSelectedFile().toPath();
        if (!filePath.getFileName().toString().toLowerCase().endsWith(".txt")) {
            filePath = filePath.resolveSibling(filePath.getFileName() + ".txt");
        }
        if (Files.exists(filePath)) {
            int answer = JOptionPane.showConfirmDialog(mainPanel,
                    "Datoteka već postoji. Želite li je zamijeniti?",
                    "Potvrda spremanja", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
        }

        try {
            manager.exportReport(filePath);
            showMessage("Izvještaj je spremljen: " + filePath);
        } catch (IOException ex) {
            showMessage("Greška pri spremanju izvještaja: " + ex.getMessage());
        } catch (MongoException ex) {
            showDatabaseError(ex);
        }
    }

    private boolean requireSelectedDog() {
        if (selectedDog == null) {
            showMessage("Prvo odaberite psa u tabeli.");
            return false;
        }
        return true;
    }

    private void clearFields() {
        dogTable.clearSelection();
        selectedDog = null;
        nameField.setText("");
        ageField.setText("");
        breedField.setText("");
        statusCombo.setSelectedIndex(0);
        sizeCombo.setSelectedIndex(0);
    }

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(mainPanel, message);
    }

    private void showDatabaseError(MongoException ex) {
        showMessage("Greška pri radu s MongoDB bazom: " + ex.getMessage());
    }

    public JPanel getMainPanel() {
        return mainPanel;
    }

    {
// GUI initializer generated by IntelliJ IDEA GUI Designer
// >>> IMPORTANT!! <<<
// DO NOT EDIT OR ADD ANY CODE HERE!
        $$$setupUI$$$();
    }

    /**
     * Method generated by IntelliJ IDEA GUI Designer
     * >>> IMPORTANT!! <<<
     * DO NOT edit this method OR call it in your code!
     *
     * @noinspection ALL
     */
    private void $$$setupUI$$$() {
        mainPanel = new JPanel();
        mainPanel.setLayout(new GridLayoutManager(3, 1, new Insets(10, 10, 10, 10), -1, -1));
        inputPanel = new JPanel();
        inputPanel.setLayout(new GridLayoutManager(5, 2, new Insets(0, 0, 0, 0), -1, -1));
        mainPanel.add(inputPanel, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, null, null, 0, false));
        final JLabel label1 = new JLabel();
        label1.setText("Ime:");
        inputPanel.add(label1, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        nameField = new JTextField();
        inputPanel.add(nameField, new GridConstraints(0, 1, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_WANT_GROW, GridConstraints.SIZEPOLICY_FIXED, null, new Dimension(150, -1), null, 0, false));
        final JLabel label2 = new JLabel();
        label2.setText("Dob:");
        inputPanel.add(label2, new GridConstraints(1, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        ageField = new JTextField();
        inputPanel.add(ageField, new GridConstraints(1, 1, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_WANT_GROW, GridConstraints.SIZEPOLICY_FIXED, null, new Dimension(150, -1), null, 0, false));
        final JLabel label3 = new JLabel();
        label3.setText("Pasmina:");
        inputPanel.add(label3, new GridConstraints(2, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        breedField = new JTextField();
        inputPanel.add(breedField, new GridConstraints(2, 1, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_WANT_GROW, GridConstraints.SIZEPOLICY_FIXED, null, new Dimension(150, -1), null, 0, false));
        final JLabel label4 = new JLabel();
        label4.setText("Status:");
        inputPanel.add(label4, new GridConstraints(3, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        statusCombo = new JComboBox();
        inputPanel.add(statusCombo, new GridConstraints(3, 1, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        final JLabel label5 = new JLabel();
        label5.setText("Veličina:");
        inputPanel.add(label5, new GridConstraints(4, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        sizeCombo = new JComboBox();
        inputPanel.add(sizeCombo, new GridConstraints(4, 1, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        buttonPanel = new JPanel();
        buttonPanel.setLayout(new GridLayoutManager(1, 5, new Insets(0, 0, 0, 0), -1, -1, true, false));
        mainPanel.add(buttonPanel, new GridConstraints(1, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, null, null, 0, false));
        addButton = new JButton();
        addButton.setText("Upiši psa");
        buttonPanel.add(addButton, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        updateButton = new JButton();
        updateButton.setText("Ažuriraj");
        buttonPanel.add(updateButton, new GridConstraints(0, 1, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        deleteButton = new JButton();
        deleteButton.setText("Briši");
        buttonPanel.add(deleteButton, new GridConstraints(0, 2, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        adoptButton = new JButton();
        adoptButton.setText("Udomi psa");
        buttonPanel.add(adoptButton, new GridConstraints(0, 3, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        exportButton = new JButton();
        exportButton.setText("Export");
        buttonPanel.add(exportButton, new GridConstraints(0, 4, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        final JScrollPane scrollPane1 = new JScrollPane();
        mainPanel.add(scrollPane1, new GridConstraints(2, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_WANT_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_WANT_GROW, null, null, null, 0, false));
        dogTable = new JTable();
        scrollPane1.setViewportView(dogTable);
    }

    /**
     * @noinspection ALL
     */
    public JComponent $$$getRootComponent$$$() {
        return mainPanel;
    }

}

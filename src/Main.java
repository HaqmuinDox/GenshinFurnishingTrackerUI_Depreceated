import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.*;
import java.util.Vector;

public class Main {

    private static String _name_of_furnishing;
    private static JMenuItem _runMenuItem;

    public static void main(String[] args) {
        JFrame frame = new JFrame("Furnishing Tracker");
        frame.setSize(600,600);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        JPanel outerPanel = new JPanel(new BorderLayout());
        CardLayout cardLayout = new CardLayout();
        JPanel cardPanel = new JPanel(cardLayout);
        cardPanel.setSize(600,500);



        JMenuBar menuBar= new JMenuBar();
        JMenu fileMenu = new JMenu("File");

        JMenuItem toggleIngredients = new JMenuItem("Ingredients List");
        JMenuItem toggleFurnishingSets = new JMenuItem("Furnishing Sets");

        JTable furnishingSetsTable = fetchFurnishingSetsFromDB();
        JScrollPane furnishingSetsUnobtained = new JScrollPane(furnishingSetsTable);

        JTable ingredientsRequiredTable = fetchIngredientsFromDatabase();
        JScrollPane ingredientsRequiredTableScrollpane = new JScrollPane(ingredientsRequiredTable);

        toggleIngredients.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                cardLayout.show(cardPanel, "Ingredients");
                furnishingSetsUnobtained.setViewportView(fetchFurnishingSetsFromDB());
                furnishingSetsUnobtained.revalidate();
                furnishingSetsUnobtained.repaint();
            }
        });

        toggleFurnishingSets.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                cardLayout.show(cardPanel, "FurnishingSets");
                ingredientsRequiredTableScrollpane.setViewportView(fetchIngredientsFromDatabase());
                ingredientsRequiredTableScrollpane.revalidate();
                ingredientsRequiredTableScrollpane.repaint();
            }
        });

        JPanel outsideFurnishingSetsScrollPane = new JPanel(new BorderLayout());
        JPanel outsideIngredientsScrollPane = new JPanel(new BorderLayout());
        JPanel buttonsPane = new JPanel(new FlowLayout());

        JTextField furnishing_name = new JTextField(20);
        JButton toggle_furnishing_button = new JButton("Toggle ''Obtained''");


        buttonsPane.add(furnishing_name);
        buttonsPane.add(toggle_furnishing_button);
        outsideFurnishingSetsScrollPane.add(buttonsPane, BorderLayout.SOUTH);


        toggle_furnishing_button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                _name_of_furnishing = furnishing_name.getText();
                toggleTheFurnishing(_name_of_furnishing);
                updateAfterTogglingFurnishingSet();
                furnishingSetsUnobtained.setViewportView(fetchFurnishingSetsFromDB());
                furnishingSetsUnobtained.revalidate();
                furnishingSetsUnobtained.repaint();
            }
        });

        _runMenuItem = new JMenuItem("Get new Furnishing Info");
        _runMenuItem.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int response = JOptionPane.showConfirmDialog(frame,
                        "Are you sure you want to proceed?",
                        "Confirm",
                        JOptionPane.YES_NO_OPTION);

                // Handle the user's response
                if (response == JOptionPane.YES_OPTION) {
                    runPythonScript();
                } else if (response == JOptionPane.NO_OPTION) {
                    JOptionPane.showMessageDialog(frame, "Data will not be updated");
                } else {
                }

            }
        });

        fileMenu.add(toggleFurnishingSets);
        fileMenu.add(toggleIngredients);
        fileMenu.add(_runMenuItem);
        menuBar.add(fileMenu);
        outerPanel.add(menuBar, BorderLayout.NORTH);

        outsideFurnishingSetsScrollPane.add(furnishingSetsUnobtained);
        outsideIngredientsScrollPane.add(ingredientsRequiredTableScrollpane);

        cardPanel.add(outsideFurnishingSetsScrollPane, "FurnishingSets");
        cardPanel.add(outsideIngredientsScrollPane, "Ingredients");
        outerPanel.add(cardPanel, BorderLayout.CENTER);

        frame.add(outerPanel);
        cardLayout.show(cardPanel, "Ingredients");
        frame.setVisible(true);
    }

    private static void toggleTheFurnishing(String name) {
        String sql = "UPDATE FurnishingSets "
                + "SET obtained = "
                    + "(CASE "
                        + "WHEN FurnishingSets.obtained = 0 THEN 1 "
                        + "ELSE 0 "
                    + "END)"
                + "WHERE name = (?)";
        try (Connection conn = connect()) {
            assert conn != null;
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, name);

                int rowsAffected = stmt.executeUpdate();
                System.out.println("Data inserted successfully. Rows affected: " + rowsAffected);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            System.err.println("Database query failed.");
        }
    }

    private static Connection connect() {
        // SQLite database file path
        String url = "jdbc:sqlite:C:\\Users\\DAN\\PycharmProjects\\pythonProject3\\newdb.db";
        Connection conn = null;
        try {
            // Create a connection to the database
            conn = DriverManager.getConnection(url);
            System.out.println("Connection to SQLite has been established.");
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return conn;
    }

    private static JTable fetchIngredientsFromDatabase() {
        String sql = "SELECT name, req FROM Ingredients WHERE req > 0 ORDER BY req ASC";

        System.out.println("fetchIngredientsFromDatabase was run");
        return new JTable(getTableModelFromDB(sql));
    }

    private static JTable fetchFurnishingSetsFromDB() {
        String sql = "SELECT name, obtained FROM FurnishingSets ORDER BY obtained ASC";
        System.out.println("fetchFurnishingSetsFromDB was run");
        return new JTable(getTableModelFromDB(sql));
    }

    private static DefaultTableModel getTableModelFromDB(String query) {
        DefaultTableModel tableModel = new DefaultTableModel();
        try (Connection conn = connect();
             Statement stmt = conn.createStatement();

             ResultSet rs = stmt.executeQuery(query)) {

            // Get metadata for column names
            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();

            // Add column names to the table model
            Vector<String> columnNames = new Vector<>();
            for (int column = 1; column <= columnCount; column++) {
                columnNames.add(metaData.getColumnName(column));
            }
            tableModel.setColumnIdentifiers(columnNames);

            // Add rows to the table model
            Vector<Object> row;
            while (rs.next()) {
                row = new Vector<>(columnCount);
                for (int columnIndex = 1; columnIndex <= columnCount; columnIndex++) {
                    row.add(rs.getObject(columnIndex));
                }
                tableModel.addRow(row);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "Error fetching data from the database!");
        }
        return tableModel;
    }

    private static void updateAfterTogglingFurnishingSet() {
        try (Connection conn = connect()) {
            if (conn != null) {
                System.out.println("Connected to the database.");

                // Update Furnishings.required using a nested query
                String updateFurnishingsQuery = """
                    UPDATE Furnishings
                    SET required = (
                        SELECT MAX(quantity)
                        FROM Furnishing_FurnishingSets
                        WHERE furnishingID = Furnishings.id
                    )
                """;

                try (PreparedStatement pstmt = conn.prepareStatement(updateFurnishingsQuery)) {
                    pstmt.executeUpdate();
                    System.out.println("Furnishings.required updated successfully.");
                }

                // Update Ingredients.req based on conditions
                String updateIngredientsQuery = """
                    UPDATE Ingredients
                    SET req = (
                        SELECT COALESCE(SUM(
                            CASE
                                WHEN FurnishingSets.obtained = 0 THEN 
                                    (CASE 
                                        WHEN Furnishings.ingredient1id = Ingredients.id THEN Furnishings.quantity1
                                        WHEN Furnishings.ingredient2id = Ingredients.id THEN Furnishings.quantity2
                                        WHEN Furnishings.ingredient3id = Ingredients.id THEN Furnishings.quantity3
                                        ELSE 0
                                    END) * Furnishings.required
                                ELSE 0
                            END
                        ), 0)
                        FROM Furnishings
                        JOIN Furnishing_FurnishingSets ON Furnishings.id = Furnishing_FurnishingSets.furnishingID
                        JOIN FurnishingSets ON Furnishing_FurnishingSets.furnishingSetID = FurnishingSets.id
                        WHERE Ingredients.id IN (Furnishings.ingredient1id, Furnishings.ingredient2id, Furnishings.ingredient3id)
                    )
                """;

                try (PreparedStatement pstmt = conn.prepareStatement(updateIngredientsQuery)) {
                    pstmt.executeUpdate();
                    System.out.println("Ingredients.req updated successfully.");
                }

            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    private static void runPythonScript() {
        try {
            // Specify the command to run your Python script
            _runMenuItem.setEnabled(false);
            // Path to the Python executable in the virtual environment
            String pythonExecutable = "scripts/main.exe";

            ProcessBuilder pb = new ProcessBuilder(pythonExecutable);

            // Redirect error and input streams for better logging
            pb.redirectErrorStream(true);

            // Start the process
            Process process = pb.start();

            // Read the output from the Python script
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println(line);  // Print each line of output
            }

            // Wait for the process to finish and get the exit code
            int exitCode = process.waitFor();
            System.out.println("Python script exited with code: " + exitCode);
            _runMenuItem.setEnabled(true);

        } catch (IOException | InterruptedException ex) {
            ex.printStackTrace();
        }
    }
}
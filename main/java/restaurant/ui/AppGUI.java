package restaurant.ui;

import restaurant.common.Inspection;
import restaurant.common.RestaurantSummary;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Graphical user interface for the NYC restaurant app (Phase 2.3).
 *
 * One tab per feature. Each tab has its input fields, a Search button and a
 * results area. All work is delegated to RestaurantProcessor; this class only
 * collects input and displays output, exactly like the console UI.
 *
 * Run with: restaurant.ui.AppGUI (it has its own main method).
 */
public class AppGUI {

    private static final String NO_DATA = "No data found";
    private static final String NO_RESTAURANTS = "No restaurants found";

    private static final String RATINGS_FILE = "ratings.csv";
    private static final String INSPECTIONS_FILE = "inspections.csv";
    private static final String ZIP_CODES_FILE = "nyc-zip-codes.csv";

    private final RestaurantProcessor processor;
    private final JFrame frame;

    public AppGUI(RestaurantProcessor processor) {
        this.processor = processor;
        this.frame = new JFrame("NYC Restaurant Explorer");

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Inspection", buildInspectionTab());
        tabs.addTab("Restaurant Info", buildRestaurantInfoTab());
        tabs.addTab("Neighborhood", buildNeighborhoodTab());
        tabs.addTab("Neighborhood + Cuisine", buildNeighborhoodAndCuisineTab());
        tabs.addTab("Best by Cuisine", buildBestByCuisineTab());

        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(tabs);
        frame.setSize(1000, 650);
        frame.setLocationRelativeTo(null);
    }

    public void show() {
        frame.setVisible(true);
    }

    // ---------------------------------------------------------------------
    // Phase 1 features
    // ---------------------------------------------------------------------

    /** Phase 1, option 1: inspection for a restaurant. */
    private JPanel buildInspectionTab() {
        JTextField name = new JTextField(30);
        JTextArea output = newOutputArea();
        Runnable search = () -> showResult(output, () -> {
            Optional<Inspection> inspection =
                    processor.getInspectionForRestaurant(name.getText().trim().toUpperCase());
            return inspection.map(Inspection::toString).orElse(NO_DATA);
        }, NO_DATA);
        return buildTab("Show the latest inspection for a restaurant.",
                new String[]{"Restaurant name:"}, new JTextField[]{name}, search, output);
    }

    /** Phase 1, option 2: restaurant info (rating + inspection). */
    private JPanel buildRestaurantInfoTab() {
        JTextField name = new JTextField(30);
        JTextArea output = newOutputArea();
        Runnable search = () -> showResult(output, () -> {
            Optional<RestaurantSummary> summary = processor.getRestaurantInfo(name.getText().trim());
            return summary.map(RestaurantSummary::toString).orElse(NO_DATA);
        }, NO_DATA);
        return buildTab("Show review and inspection info for a restaurant.",
                new String[]{"Restaurant name:"}, new JTextField[]{name}, search, output);
    }

    /** Phase 1, option 3: all restaurants in a neighborhood. */
    private JPanel buildNeighborhoodTab() {
        JTextField neighborhood = new JTextField(30);
        JTextArea output = newOutputArea();
        Runnable search = () -> showResult(output, () -> {
            List<RestaurantSummary> list =
                    processor.getRestaurantsInNeighborhood(neighborhood.getText().trim());
            return list.isEmpty() ? NO_DATA : joinLines(list);
        }, NO_DATA);
        return buildTab("List every restaurant in a neighborhood (A-Z).",
                new String[]{"Neighborhood:"}, new JTextField[]{neighborhood}, search, output);
    }

    // ---------------------------------------------------------------------
    // Phase 2 features
    // ---------------------------------------------------------------------

    /** Phase 2, Feature #1: search by neighborhood and cuisine. */
    private JPanel buildNeighborhoodAndCuisineTab() {
        JTextField neighborhood = new JTextField(30);
        JTextField cuisine = new JTextField(30);
        JTextArea output = newOutputArea();
        Runnable search = () -> showResult(output, () -> {
            List<RestaurantSummary> list = processor.getRestaurantsByNeighborhoodAndCuisine(
                    neighborhood.getText().trim(), cuisine.getText().trim());
            return list.isEmpty() ? NO_RESTAURANTS : joinLines(list);
        }, NO_RESTAURANTS);
        return buildTab("Find restaurants of one cuisine in a neighborhood (A-Z).",
                new String[]{"Neighborhood:", "Cuisine:"},
                new JTextField[]{neighborhood, cuisine}, search, output);
    }

    /** Phase 2, Feature #2: best restaurants by cuisine in a neighborhood. */
    private JPanel buildBestByCuisineTab() {
        JTextField neighborhood = new JTextField(30);
        JTextArea output = newOutputArea();
        Runnable search = () -> showResult(output, () -> {
            Map<String, List<RestaurantSummary>> best =
                    processor.getBestRestaurantsByCuisine(neighborhood.getText().trim());
            if (best.isEmpty()) {
                return NO_RESTAURANTS;
            }
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, List<RestaurantSummary>> entry : best.entrySet()) {
                sb.append(entry.getKey()).append(":\n");
                for (RestaurantSummary s : entry.getValue()) {
                    sb.append("    ").append(s).append('\n');
                }
            }
            return sb.toString();
        }, NO_RESTAURANTS);
        return buildTab("For each cuisine in a neighborhood, show the highest-rated restaurant(s).",
                new String[]{"Neighborhood:"}, new JTextField[]{neighborhood}, search, output);
    }

    // ---------------------------------------------------------------------
    // Layout and display helpers
    // ---------------------------------------------------------------------

    /**
     * Builds one tab: a description, labelled input fields, a Search button and
     * a scrollable results area. Pressing Enter in any field also searches.
     */
    private JPanel buildTab(String description, String[] labels, JTextField[] fields,
                            Runnable search, JTextArea output) {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 3;
        JLabel heading = new JLabel(description);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD));
        form.add(heading, c);
        c.gridwidth = 1;

        for (int i = 0; i < fields.length; i++) {
            c.gridy = i + 1;
            c.gridx = 0;
            c.fill = GridBagConstraints.NONE;
            c.weightx = 0;
            form.add(new JLabel(labels[i]), c);

            c.gridx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.weightx = 1;
            form.add(fields[i], c);
            fields[i].addActionListener(e -> search.run());
        }

        JButton searchButton = new JButton("Search");
        searchButton.addActionListener(e -> search.run());
        JButton clearButton = new JButton("Clear");
        clearButton.addActionListener(e -> {
            for (JTextField f : fields) {
                f.setText("");
            }
            output.setText("");
            fields[0].requestFocusInWindow();
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        buttons.add(searchButton);
        buttons.add(clearButton);
        c.gridx = 1;
        c.gridy = fields.length + 1;
        c.fill = GridBagConstraints.NONE;
        c.weightx = 0;
        form.add(buttons, c);

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));
        panel.add(form, BorderLayout.NORTH);
        panel.add(new JScrollPane(output), BorderLayout.CENTER);
        return panel;
    }

    private static JTextArea newOutputArea() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setMargin(new Insets(6, 6, 6, 6));
        return area;
    }

    /**
     * Runs a lookup and shows its text. Blank input makes the processor throw
     * IllegalArgumentException, which is shown as the "nothing found" message,
     * matching the console UI. Any other failure is reported in a dialog.
     */
    private void showResult(JTextArea output, Supplier<String> lookup, String emptyMessage) {
        try {
            output.setText(lookup.get());
        } catch (IllegalArgumentException e) {
            output.setText(emptyMessage);
        } catch (RuntimeException e) {
            output.setText("");
            JOptionPane.showMessageDialog(frame, "Something went wrong: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
        output.setCaretPosition(0);
    }

    private static String joinLines(List<RestaurantSummary> list) {
        StringBuilder sb = new StringBuilder();
        for (RestaurantSummary s : list) {
            sb.append(s).append('\n');
        }
        return sb.toString();
    }

    // ---------------------------------------------------------------------
    // Startup
    // ---------------------------------------------------------------------

    /**
     * Finds the folder holding the CSV files: the working directory, or
     * main/java when run from the project root.
     */
    private static String findDataDirectory() {
        String[] candidates = {".", "main/java"};
        for (String dir : candidates) {
            if (new File(dir, RATINGS_FILE).isFile()) {
                return dir;
            }
        }
        return ".";
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Fall back to the default look and feel.
            }

            String dir = findDataDirectory();
            RestaurantProcessor processor;
            try {
                processor = new RestaurantProcessor(
                        new RatingReader(new File(dir, RATINGS_FILE).getPath()),
                        new InspectionReader(new File(dir, INSPECTIONS_FILE).getPath()),
                        new ZipCodeReader(new File(dir, ZIP_CODES_FILE).getPath()));
            } catch (RuntimeException e) {
                JOptionPane.showMessageDialog(null,
                        "Could not load the data files (" + RATINGS_FILE + ", " + INSPECTIONS_FILE
                                + ", " + ZIP_CODES_FILE + ").\n" + e.getMessage(),
                        "Startup error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            new AppGUI(processor).show();
        });
    }
}
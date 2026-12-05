package restaurant.ui;

import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;

import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Optional;
import java.util.Scanner;

public class UI {
    private static final String NO_DATA = "No data found";
    private static final String NO_RESTAURANTS = "No restaurants found";

    private RestaurantProcessor processor;

    public UI(RestaurantProcessor rp){
        this.processor = rp;
    }

    public void doInspectionForRestaurant(Scanner scanner){
        System.out.println("Enter a restaurant name: ");
        String name = scanner.nextLine().trim();
        Optional<Inspection> inspection;
        try {
            inspection = processor.getInspectionForRestaurant(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            inspection = Optional.empty(); // blank input
        }
        if (inspection.isPresent()) {
            System.out.println(inspection.get());
        } else {
            System.out.println(NO_DATA);
        }
    }

    public void doRestaurantInfo(Scanner scanner){
        System.out.println("Enter a restaurant name: ");
        String name = scanner.nextLine().trim();
        Optional<RestaurantSummary> summary;
        try {
            summary = processor.getRestaurantInfo(name);
        } catch (IllegalArgumentException e) {
            summary = Optional.empty(); // blank input
        }
        if (summary.isPresent()) {
            System.out.println(summary.get());
        } else {
            System.out.println(NO_DATA);
        }
    }

    public void doRestaurantsInNeighborhood(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String name = scanner.nextLine().trim();
        List<RestaurantSummary> list;
        try {
            list = processor.getRestaurantsInNeighborhood(name);
        } catch (IllegalArgumentException e) {
            list = List.of(); // blank input
        }
        if (list.isEmpty()) {
            System.out.println(NO_DATA);
        } else {
            list.forEach(r -> System.out.println(r));
        }
    }

    // Phase 2 - Feature #1
    public void doNeighborhoodAndCuisine(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String neighborhood = scanner.nextLine().trim();
        System.out.println("Enter a cuisine type: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String cuisine = scanner.nextLine().trim();
        List<RestaurantSummary> list;
        try {
            list = processor.getRestaurantsByNeighborhoodAndCuisine(neighborhood, cuisine);
        } catch (IllegalArgumentException e) {
            list = List.of(); // blank input
        }
        if (list.isEmpty()) {
            System.out.println(NO_RESTAURANTS);
        } else {
            list.forEach(r -> System.out.println(r));
        }
    }

    // Phase 2 - Feature #2
    public void doBestRestaurantsByCuisine(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String neighborhood = scanner.nextLine().trim();
        Map<String, List<RestaurantSummary>> best;
        try {
            best = processor.getBestRestaurantsByCuisine(neighborhood);
        } catch (IllegalArgumentException e) {
            best = Map.of(); // blank input
        }
        if (best.isEmpty()) {
            System.out.println(NO_RESTAURANTS);
        } else {
            for (Map.Entry<String, List<RestaurantSummary>> entry : best.entrySet()) {
                System.out.println(entry.getKey() + ":");
                entry.getValue().forEach(r -> System.out.println("  " + r));
            }
        }
    }

    public void doNeighborhoodReport(Scanner scanner) {
        System.out.println("Enter a neighborhood name: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String neighborhood = scanner.nextLine().trim();
        try {
            Optional<NeighborhoodReport> result = processor.getNeighborhoodReport(neighborhood);
            if (result.isEmpty()) {
                System.out.println(NO_RESTAURANTS);
                return;
            }
            NeighborhoodReport report = result.get();
            System.out.println("Number of restaurants: " + report.restaurantCount);
            System.out.println("Average review rating: " + (report.averageReviewRating.isPresent()
                    ? String.format(Locale.ROOT, "%.2f", report.averageReviewRating.getAsDouble()) : "N/A"));
            System.out.println("Average inspection score: " + (report.averageInspectionScore.isPresent()
                    ? String.format(Locale.ROOT, "%.2f", report.averageInspectionScore.getAsDouble()) : "N/A"));
            System.out.println("Average price level: " + (report.averagePriceLevel.isPresent()
                    ? String.format(Locale.ROOT, "%.2f", report.averagePriceLevel.getAsDouble()) : "N/A"));
            System.out.println("Most common cuisine: " + (report.mostCommonCuisines.isEmpty()
                    ? "N/A" : String.join(", ", report.mostCommonCuisines)));
        } catch (IllegalArgumentException e) {
            System.out.println(NO_RESTAURANTS);
        } catch (IllegalStateException e) {
            System.out.println("Unable to create report: " + e.getMessage());
        }
    }

    public void doRestaurantsByPriceLevel(Scanner scanner) {
        System.out.println("Enter a neighborhood name: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String neighborhood = scanner.nextLine().trim();
        int priceLevel;
        while (true) {
            System.out.println("Enter a price level (1-4): ");
            if (!scanner.hasNextLine()) {
                return;
            }
            try {
                priceLevel = Integer.parseInt(scanner.nextLine().trim());
                if (priceLevel >= 1 && priceLevel <= 4) {
                    break;
                }
            } catch (NumberFormatException e) {
                // Invalid input is handled below, then only the price is requested again.
            }
            System.out.println("Invalid selection");
        }

        try {
            List<RestaurantSummary> results = processor.getRestaurantsByPriceLevel(neighborhood, priceLevel);
            if (results.isEmpty()) {
                System.out.println(NO_RESTAURANTS);
            } else {
                results.forEach(System.out::println);
            }
        } catch (IllegalArgumentException e) {
            System.out.println(NO_RESTAURANTS);
        } catch (IllegalStateException e) {
            System.out.println("Unable to list restaurants: " + e.getMessage());
        }
    }

    public void showMenu(){
        System.out.println("1: Show inspection for restaurant\n2: Show restaurant info\n3: Get restaurants in neighborhood"
                + "\n4: Search by neighborhood and cuisine\n5: Best restaurants by cuisine in neighborhood"
                + "\n6: Neighborhood report\n7: Restaurants by price level\n0: Exit");
    }

    public void start() {

        Scanner scanner = new Scanner(System.in);
        while (true){
            showMenu();
            System.out.println("Hello! Please select an option: ");
            if (!scanner.hasNextLine()) {
                break; // input closed
            }
            String input = scanner.nextLine().trim();
            if (input.equals("1")){
                doInspectionForRestaurant(scanner);
            } else if (input.equals("2")){
                doRestaurantInfo(scanner);
            } else if (input.equals("3")){
                doRestaurantsInNeighborhood(scanner);
            } else if (input.equals("4")){
                doNeighborhoodAndCuisine(scanner);
            } else if (input.equals("5")){
                doBestRestaurantsByCuisine(scanner);
            } else if (input.equals("6")){
                doNeighborhoodReport(scanner);
            } else if (input.equals("7")){
                doRestaurantsByPriceLevel(scanner);
            } else if (input.equals("0")){
                break;
            } else {
                System.out.println("Invalid selection");
            }
        }

    }
}

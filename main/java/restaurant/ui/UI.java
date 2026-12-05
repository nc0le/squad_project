package restaurant.ui;

import restaurant.common.Inspection;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;

import java.util.List;
import java.util.Map;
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
        String neighborhood = scanner.nextLine().trim();
        System.out.println("Enter a cuisine type: ");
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

    public void showMenu(){
        System.out.println("1: Show inspection for restaurant\n2: Show restaurant info\n3: Get restaurants in neighborhood\n4: Search by neighborhood and cuisine\n5: Best restaurants by cuisine in neighborhood\n0: Exit");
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
            } else if (input.equals("0")){
                break;
            } else {
                System.out.println("Invalid selection");
            }
        }

    }
}
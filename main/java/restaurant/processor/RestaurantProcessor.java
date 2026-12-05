package restaurant.processor;

import restaurant.common.Inspection;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;

import java.util.*;


public class RestaurantProcessor {

    protected final List<Rating> ratings;
    protected final List<Inspection> inspections;
    protected final List<ZipCode> zipCodes;

    public RestaurantProcessor(RatingReader ratingReader,
                               InspectionReader inspectionReader,
                               ZipCodeReader zipCodeReader) {
        Objects.requireNonNull(ratingReader, "ratingReader must not be null");
        Objects.requireNonNull(inspectionReader, "inspectionReader must not be null");
        Objects.requireNonNull(zipCodeReader, "zipCodeReader must not be null");

        // Load each file once; unmodifiable so callers can't change our data.
        this.ratings = Collections.unmodifiableList(ratingReader.readRatings());
        this.inspections = Collections.unmodifiableList(inspectionReader.readInspections());
        this.zipCodes = Collections.unmodifiableList(zipCodeReader.readZipCodes());
    }



    public Optional<Inspection> getInspectionForRestaurant(String dba) {
        requireNonBlank(dba, "Restaurant name");
        for (Inspection inspection : inspections) {
            if (sameText(inspection.restaurant, dba)) {
                return Optional.of(inspection);
            }
        }
        return Optional.empty();
    }


    public Optional<RestaurantSummary> getRestaurantInfo(String name) {
        requireNonBlank(name, "Restaurant name");
        String target = name.trim();
        for (Rating r : ratings) {
            if (r.restaurant != null && r.restaurant.trim().equalsIgnoreCase(target)) {
                return Optional.of(buildSummary(r));
            }
        }
        return Optional.empty();
    }


    public List<RestaurantSummary> getRestaurantsInNeighborhood(String neighborhood) {
        requireNonBlank(neighborhood, "Neighborhood");
        String target = neighborhood.trim();

        Set<String> zipsInNeighborhood = new HashSet<>();
        for (ZipCode z : zipCodes) {
            // Case-insensitive so "CENTRAL HARLEM" matches "Central Harlem".
            if (z.neighborhood != null && z.neighborhood.trim().equalsIgnoreCase(target)) {
                zipsInNeighborhood.add(z.zip.trim());
            }
        }

        List<RestaurantSummary> results = new ArrayList<>();
        for (Rating r : ratings) {
            if (r.zip != null && zipsInNeighborhood.contains(r.zip.trim())) {
                results.add(buildSummary(r));
            }
        }

        results.sort((a, b) -> a.restaurant.compareToIgnoreCase(b.restaurant));
        return results;
    }

    // ---------------------------------------------------------------------
    // Phase 2 - Feature #1: Search by Neighborhood and Cuisine
    // ---------------------------------------------------------------------

    /**
     * Returns every restaurant in the neighborhood whose cuisine matches,
     * sorted alphabetically by restaurant name. Matching ignores case and
     * surrounding whitespace.
     *
     * @throws IllegalArgumentException if either argument is null or blank
     */
    public List<RestaurantSummary> getRestaurantsByNeighborhoodAndCuisine(String neighborhood,
                                                                          String cuisine) {
        requireNonBlank(neighborhood, "Neighborhood");
        requireNonBlank(cuisine, "Cuisine");

        List<RestaurantSummary> results = new ArrayList<>();
        // getRestaurantsInNeighborhood() already returns the list sorted by name.
        for (RestaurantSummary s : getRestaurantsInNeighborhood(neighborhood)) {
            if (sameText(s.cuisine, cuisine)) {
                results.add(s);
            }
        }
        return results;
    }

    // ---------------------------------------------------------------------
    // Phase 2 - Feature #2: Best Restaurants by Cuisine in Neighborhood
    // ---------------------------------------------------------------------

    /**
     * For each cuisine with at least one restaurant in the neighborhood, returns
     * the restaurant(s) with the highest review rating. Ties are all kept.
     * Cuisines are ordered alphabetically; restaurants within a cuisine are
     * ordered alphabetically by name. Restaurants whose rating is not a number
     * or whose cuisine is blank cannot be ranked and are skipped.
     *
     * @throws IllegalArgumentException if the neighborhood is null or blank
     */
    public Map<String, List<RestaurantSummary>> getBestRestaurantsByCuisine(String neighborhood) {
        requireNonBlank(neighborhood, "Neighborhood");

        Map<String, List<RestaurantSummary>> best = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Map<String, Double> bestRating = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (RestaurantSummary s : getRestaurantsInNeighborhood(neighborhood)) {
            Optional<Double> rating = parseRating(s.rating);
            if (rating.isEmpty() || s.cuisine == null || s.cuisine.isBlank()) {
                continue;
            }
            String cuisine = s.cuisine.trim();
            Double currentBest = bestRating.get(cuisine);

            if (currentBest == null || rating.get() > currentBest) {
                // New cuisine, or a new highest rating: start a fresh list.
                bestRating.put(cuisine, rating.get());
                List<RestaurantSummary> list = new ArrayList<>();
                list.add(s);
                best.put(cuisine, list);
            } else if (rating.get().equals(currentBest)) {
                // Tie with the current highest rating: keep both.
                best.get(cuisine).add(s);
            }
        }
        return best;
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    /** Parses a review rating; empty if it is missing or not a number. */
    private static Optional<Double> parseRating(String value) {
        if (value == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(Double.parseDouble(value.trim()));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** Joins a rating with its inspection (matched by restaurant name). */
    RestaurantSummary buildSummary(Rating r) {
        Optional<Inspection> inspection = Optional.empty();//findInspection(r.restaurant);
        for (Inspection in : inspections) {
            if (sameText(in.restaurant, r.restaurant)) {
                inspection = Optional.of(in);
                break;
            }
        }

        // A restaurant in ratings.csv might still be missing from inspections.csv.
        String street = inspection.map(i -> i.street).orElse("N/A");
        String grade = inspection.map(i -> i.grade).orElse("N/A");
        String score = inspection.map(i -> i.score).orElse("N/A");

        return new RestaurantSummary(
                r.restaurant, street, r.zip, r.cuisine, r.rating, r.priceLevel, grade, score);
    }

    static boolean sameText(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    private static void requireNonBlank(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be empty.");
        }
    }
}
package restaurant.processor;

import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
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

    /** Missing numeric values are excluded from their respective averages. */
    public Optional<NeighborhoodReport> getNeighborhoodReport(String neighborhood) {
        requireNonBlank(neighborhood, "Neighborhood");
        List<RestaurantSummary> restaurants = getRestaurantsInNeighborhood(neighborhood);
        if (restaurants.isEmpty()) {
            return Optional.empty();
        }

        double ratingSum = 0;
        double scoreSum = 0;
        double priceSum = 0;
        int ratingCount = 0;
        int scoreCount = 0;
        int priceCount = 0;
        Map<String, Integer> cuisineCounts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (RestaurantSummary restaurant : restaurants) {
            OptionalDouble rating = readNonNegativeNumber(restaurant.rating, "Review rating");
            if (rating.isPresent()) {
                ratingSum += rating.getAsDouble();
                ratingCount++;
            }
            OptionalDouble score = readNonNegativeNumber(restaurant.inspectionScore, "Inspection score");
            if (score.isPresent()) {
                scoreSum += score.getAsDouble();
                scoreCount++;
            }
            int price = readPriceLevel(restaurant.priceLevel);
            if (price != 0) {
                priceSum += price;
                priceCount++;
            }
            if (!isUnavailable(restaurant.cuisine)) {
                cuisineCounts.merge(restaurant.cuisine.trim(), 1, Integer::sum);
            }
        }

        List<String> mostCommonCuisines = new ArrayList<>();
        int highestCount = cuisineCounts.isEmpty() ? 0 : Collections.max(cuisineCounts.values());
        for (Map.Entry<String, Integer> entry : cuisineCounts.entrySet()) {
            if (entry.getValue() == highestCount) {
                mostCommonCuisines.add(entry.getKey());
            }
        }

        return Optional.of(new NeighborhoodReport(restaurants.size(),
                average(ratingSum, ratingCount), average(scoreSum, scoreCount),
                average(priceSum, priceCount), mostCommonCuisines));
    }

    /** Returns affordable restaurants with higher price levels first, then by name. */
    public List<RestaurantSummary> getRestaurantsByPriceLevel(String neighborhood, int maxPriceLevel) {
        requireNonBlank(neighborhood, "Neighborhood");
        if (maxPriceLevel < 1 || maxPriceLevel > 4) {
            throw new IllegalArgumentException("Price level must be an integer between 1 and 4.");
        }

        List<RestaurantSummary> results = new ArrayList<>();
        for (RestaurantSummary restaurant : getRestaurantsInNeighborhood(neighborhood)) {
            int price = readPriceLevel(restaurant.priceLevel);
            if (price != 0 && price <= maxPriceLevel) {
                results.add(restaurant);
            }
        }
        results.sort(Comparator.comparingInt((RestaurantSummary r) -> readPriceLevel(r.priceLevel))
                .reversed().thenComparing(r -> r.restaurant, String.CASE_INSENSITIVE_ORDER));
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
     * ordered alphabetically by name. Restaurants whose rating is missing,
     * nonnumeric, nonfinite, or negative, or whose cuisine is blank, are skipped.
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
            } else if (rating.get().doubleValue() == currentBest.doubleValue()) {
                // Tie with the current highest rating: keep both.
                best.get(cuisine).add(s);
            }
        }
        return best;
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    /** Parses a review rating; empty if it cannot be used for ranking. */
    private static Optional<Double> parseRating(String value) {
        if (value == null) {
            return Optional.empty();
        }
        try {
            double rating = Double.parseDouble(value.trim());
            return Double.isFinite(rating) && rating >= 0 ? Optional.of(rating) : Optional.empty();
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

    private static boolean isUnavailable(String value) {
        return value == null || value.isBlank() || value.trim().equalsIgnoreCase("N/A");
    }

    private static OptionalDouble readNonNegativeNumber(String value, String label) {
        if (isUnavailable(value)) {
            return OptionalDouble.empty();
        }
        try {
            double number = Double.parseDouble(value.trim());
            if (!Double.isFinite(number) || number < 0) {
                throw new IllegalStateException(label + " must be a finite, nonnegative number: " + value);
            }
            return OptionalDouble.of(number);
        } catch (NumberFormatException e) {
            throw new IllegalStateException(label + " is not numeric: " + value, e);
        }
    }

    // Zero represents unavailable data, which cannot satisfy a price filter.
    private static int readPriceLevel(String value) {
        if (isUnavailable(value)) {
            return 0;
        }
        try {
            int price = Integer.parseInt(value.trim());
            if (price < 1 || price > 4) {
                throw new IllegalStateException("Stored price level must be between 1 and 4: " + value);
            }
            return price;
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Stored price level is not an integer: " + value, e);
        }
    }

    private static OptionalDouble average(double sum, int count) {
        return count == 0 ? OptionalDouble.empty() : OptionalDouble.of(sum / count);
    }

    private static void requireNonBlank(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be empty.");
        }
    }
}

import restaurant.common.Inspection;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Tests for RestaurantProcessor.getBestRestaurantsByCuisine (Feature #2). */
class GetBestRestaurantsByCuisineTest {

    // ------------------------------------------------------------------
    // Data helpers and mock readers (Data Management tier is stubbed out)
    // ------------------------------------------------------------------

    private static Rating rating(String name, String zip, String cuisine,
                                 String rating, String price) {
        return new Rating(name, zip, cuisine, rating, price);
    }

    private static Inspection inspection(String name, String street, String score, String grade) {
        return new Inspection(name, "MANHATTAN", street, "10027", "some violation", "Y",
                score, grade, "2025-01-01");
    }

    private static ZipCode zip(String neighborhood, String zip) {
        return new ZipCode("Manhattan", neighborhood, zip);
    }

    private static RestaurantProcessor processor(List<Rating> ratings,
                                                 List<Inspection> inspections,
                                                 List<ZipCode> zips) {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return ratings;
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return inspections;
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return zips;
            }
        };
        return new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);
    }

    private static List<ZipCode> harlem() {
        return Collections.singletonList(zip("Harlem", "10027"));
    }

    // ------------------------------------------------------------------
    // Tests
    // ------------------------------------------------------------------

    @org.junit.jupiter.api.Test
    void picksHighestRatedRestaurantForEachCuisine() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("OK PIZZA", "10027", "Pizza", "3.5", "1"),
                        rating("GREAT PIZZA", "10027", "Pizza", "4.8", "2"),
                        rating("GOOD PIZZA", "10027", "Pizza", "4.2", "2"),
                        rating("TACO PLACE", "10027", "Mexican", "4.0", "1")),
                Collections.singletonList(inspection("GREAT PIZZA", "BROADWAY", "9", "A")),
                harlem());

        Map<String, List<RestaurantSummary>> best = p.getBestRestaurantsByCuisine("Harlem");

        assertEquals(2, best.size());
        assertEquals(1, best.get("Pizza").size());
        assertEquals("GREAT PIZZA", best.get("Pizza").get(0).restaurant);
        assertEquals("BROADWAY", best.get("Pizza").get(0).street);
        assertEquals(1, best.get("Mexican").size());
        assertEquals("TACO PLACE", best.get("Mexican").get(0).restaurant);
    }

    @org.junit.jupiter.api.Test
    void tiedHighestRatings_allAreReturnedSortedByName() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("ZED PIZZA", "10027", "Pizza", "4.5", "1"),
                        rating("LOW PIZZA", "10027", "Pizza", "3.0", "1"),
                        rating("ACE PIZZA", "10027", "Pizza", "4.50", "2")),
                Collections.emptyList(),
                harlem());

        List<RestaurantSummary> pizza = p.getBestRestaurantsByCuisine("Harlem").get("Pizza");

        assertEquals(2, pizza.size());
        assertEquals("ACE PIZZA", pizza.get(0).restaurant);
        assertEquals("ZED PIZZA", pizza.get(1).restaurant);
    }

    @org.junit.jupiter.api.Test
    void cuisinesAreOrderedAlphabetically() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("A", "10027", "Thai", "4.0", "1"),
                        rating("B", "10027", "american", "4.0", "1"),
                        rating("C", "10027", "Mexican", "4.0", "1")),
                Collections.emptyList(),
                harlem());

        List<String> cuisines = new ArrayList<>(p.getBestRestaurantsByCuisine("Harlem").keySet());

        assertEquals(Arrays.asList("american", "Mexican", "Thai"), cuisines);
    }

    @org.junit.jupiter.api.Test
    void cuisineGroupingIgnoresCaseAndWhitespace() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("LOW PIZZA", "10027", "PIZZA", "3.0", "1"),
                        rating("HIGH PIZZA", "10027", " pizza ", "4.9", "1")),
                Collections.emptyList(),
                harlem());

        Map<String, List<RestaurantSummary>> best = p.getBestRestaurantsByCuisine("Harlem");

        assertEquals(1, best.size());
        assertEquals("HIGH PIZZA", best.get("Pizza").get(0).restaurant);
    }

    @org.junit.jupiter.api.Test
    void neighborhoodIgnoresCaseAndWhitespace() {
        RestaurantProcessor p = processor(
                Collections.singletonList(rating("JOE'S PIZZA", "10027", "Pizza", "4.5", "2")),
                Collections.emptyList(),
                Collections.singletonList(zip("Central Harlem", "10027")));

        assertEquals(1, p.getBestRestaurantsByCuisine("  central HARLEM ").size());
    }

    @org.junit.jupiter.api.Test
    void restaurantsInOtherNeighborhoods_areIgnored() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("LOCAL PIZZA", "10027", "Pizza", "3.0", "1"),
                        rating("FAR PIZZA", "10001", "Pizza", "5.0", "1")),
                Collections.emptyList(),
                Arrays.asList(zip("Harlem", "10027"), zip("Chelsea", "10001")));

        List<RestaurantSummary> pizza = p.getBestRestaurantsByCuisine("Harlem").get("Pizza");

        assertEquals(1, pizza.size());
        assertEquals("LOCAL PIZZA", pizza.get(0).restaurant);
    }

    @org.junit.jupiter.api.Test
    void missingOrNonNumericRating_isSkipped() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("NO RATING", "10027", "Pizza", null, "1"),
                        rating("BAD RATING", "10027", "Pizza", "great", "1"),
                        rating("REAL PIZZA", "10027", "Pizza", "2.0", "1")),
                Collections.emptyList(),
                harlem());

        List<RestaurantSummary> pizza = p.getBestRestaurantsByCuisine("Harlem").get("Pizza");

        assertEquals(1, pizza.size());
        assertEquals("REAL PIZZA", pizza.get(0).restaurant);
    }

    @org.junit.jupiter.api.Test
    void nonfiniteOrNegativeRatings_areSkipped() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("A NAN", "10027", "Pizza", "NaN", "1"),
                        rating("B INFINITY", "10027", "Pizza", "Infinity", "1"),
                        rating("C NEGATIVE", "10027", "Thai", "-1", "1"),
                        rating("VALID PIZZA", "10027", "Pizza", "4.0", "1")),
                Collections.emptyList(), harlem());

        Map<String, List<RestaurantSummary>> best = p.getBestRestaurantsByCuisine("Harlem");

        assertEquals(1, best.size());
        assertEquals("VALID PIZZA", best.get("Pizza").get(0).restaurant);
    }

    @org.junit.jupiter.api.Test
    void nullOrBlankCuisine_isSkipped() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("NULL CUISINE", "10027", null, "5.0", "1"),
                        rating("BLANK CUISINE", "10027", "  ", "5.0", "1"),
                        rating("JOE'S PIZZA", "10027", "Pizza", "4.0", "1")),
                Collections.emptyList(),
                harlem());

        Map<String, List<RestaurantSummary>> best = p.getBestRestaurantsByCuisine("Harlem");

        assertEquals(1, best.size());
        assertEquals("JOE'S PIZZA", best.get("Pizza").get(0).restaurant);
    }

    @org.junit.jupiter.api.Test
    void noRestaurantsInNeighborhood_returnsEmptyMap() {
        RestaurantProcessor p = processor(
                Collections.singletonList(rating("JOE'S PIZZA", "10027", "Pizza", "4.5", "2")),
                Collections.emptyList(),
                harlem());

        assertTrue(p.getBestRestaurantsByCuisine("Atlantis").isEmpty());
    }

    @org.junit.jupiter.api.Test
    void nullOrBlankNeighborhood_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(
                Collections.emptyList(), Collections.emptyList(), Collections.emptyList());

        assertThrows(IllegalArgumentException.class, () -> p.getBestRestaurantsByCuisine(null));
        assertThrows(IllegalArgumentException.class, () -> p.getBestRestaurantsByCuisine(""));
        assertThrows(IllegalArgumentException.class, () -> p.getBestRestaurantsByCuisine("   "));
    }
}

import restaurant.common.Inspection;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Tests for RestaurantProcessor.getRestaurantsByNeighborhoodAndCuisine (Feature #1). */
class GetRestaurantsByNeighborhoodAndCuisineTest {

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

    // ------------------------------------------------------------------
    // Tests
    // ------------------------------------------------------------------

    @org.junit.jupiter.api.Test
    void returnsOnlyMatchingCuisineInNeighborhood() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("JOE'S PIZZA", "10027", "Pizza", "4.5", "2"),
                        rating("TACO PLACE", "10027", "Mexican", "4.0", "1"),
                        rating("FAR PIZZA", "10001", "Pizza", "4.9", "3")),   // other neighborhood
                Collections.singletonList(inspection("JOE'S PIZZA", "BROADWAY", "9", "A")),
                Arrays.asList(zip("Harlem", "10027"), zip("Chelsea", "10001")));

        List<RestaurantSummary> results = p.getRestaurantsByNeighborhoodAndCuisine("Harlem", "Pizza");

        assertEquals(1, results.size());
        RestaurantSummary s = results.get(0);
        assertEquals("JOE'S PIZZA", s.restaurant);
        assertEquals("BROADWAY", s.street);
        assertEquals("Pizza", s.cuisine);
        assertEquals("A", s.inspectionGrade);
    }

    @org.junit.jupiter.api.Test
    void resultsSortedAlphabeticallyByName() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("zesty pizza", "10027", "Pizza", "4.0", "1"),
                        rating("BEST PIZZA", "10026", "Pizza", "4.0", "1"),
                        rating("Mama's Pizza", "10027", "Pizza", "4.0", "1")),
                Collections.emptyList(),
                Arrays.asList(zip("Harlem", "10027"), zip("Harlem", "10026")));

        List<RestaurantSummary> results = p.getRestaurantsByNeighborhoodAndCuisine("Harlem", "Pizza");

        assertEquals(3, results.size());
        assertEquals("BEST PIZZA", results.get(0).restaurant);
        assertEquals("Mama's Pizza", results.get(1).restaurant);
        assertEquals("zesty pizza", results.get(2).restaurant);
    }

    @org.junit.jupiter.api.Test
    void ignoresCaseAndWhitespace() {
        RestaurantProcessor p = processor(
                Collections.singletonList(rating("JOE'S PIZZA", "10027", "Pizza", "4.5", "2")),
                Collections.emptyList(),
                Collections.singletonList(zip("Central Harlem", "10027")));

        assertEquals(1, p.getRestaurantsByNeighborhoodAndCuisine("  CENTRAL harlem ", " pIZZA  ").size());
    }

    @org.junit.jupiter.api.Test
    void noRestaurantsWithCuisine_returnsEmptyList() {
        RestaurantProcessor p = processor(
                Collections.singletonList(rating("JOE'S PIZZA", "10027", "Pizza", "4.5", "2")),
                Collections.emptyList(),
                Collections.singletonList(zip("Harlem", "10027")));

        assertTrue(p.getRestaurantsByNeighborhoodAndCuisine("Harlem", "Thai").isEmpty());
    }

    @org.junit.jupiter.api.Test
    void unknownNeighborhood_returnsEmptyList() {
        RestaurantProcessor p = processor(
                Collections.singletonList(rating("JOE'S PIZZA", "10027", "Pizza", "4.5", "2")),
                Collections.emptyList(),
                Collections.singletonList(zip("Harlem", "10027")));

        assertTrue(p.getRestaurantsByNeighborhoodAndCuisine("Atlantis", "Pizza").isEmpty());
    }

    @org.junit.jupiter.api.Test
    void restaurantWithNullCuisine_isSkipped() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("NO CUISINE", "10027", null, "4.5", "2"),
                        rating("JOE'S PIZZA", "10027", "Pizza", "4.5", "2")),
                Collections.emptyList(),
                Collections.singletonList(zip("Harlem", "10027")));

        List<RestaurantSummary> results = p.getRestaurantsByNeighborhoodAndCuisine("Harlem", "Pizza");

        assertEquals(1, results.size());
        assertEquals("JOE'S PIZZA", results.get(0).restaurant);
    }

    @org.junit.jupiter.api.Test
    void nullOrBlankNeighborhood_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(
                Collections.emptyList(), Collections.emptyList(), Collections.emptyList());

        assertThrows(IllegalArgumentException.class,
                () -> p.getRestaurantsByNeighborhoodAndCuisine(null, "Pizza"));
        assertThrows(IllegalArgumentException.class,
                () -> p.getRestaurantsByNeighborhoodAndCuisine("", "Pizza"));
        assertThrows(IllegalArgumentException.class,
                () -> p.getRestaurantsByNeighborhoodAndCuisine("   ", "Pizza"));
    }

    @org.junit.jupiter.api.Test
    void nullOrBlankCuisine_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(
                Collections.emptyList(), Collections.emptyList(), Collections.emptyList());

        assertThrows(IllegalArgumentException.class,
                () -> p.getRestaurantsByNeighborhoodAndCuisine("Harlem", null));
        assertThrows(IllegalArgumentException.class,
                () -> p.getRestaurantsByNeighborhoodAndCuisine("Harlem", ""));
        assertThrows(IllegalArgumentException.class,
                () -> p.getRestaurantsByNeighborhoodAndCuisine("Harlem", "   "));
    }
}
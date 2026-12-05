import org.junit.jupiter.api.Test;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Tests for RestaurantProcessor.getRestaurantsByPriceLevel (Feature #4). */
class GetRestaurantsByPriceLevelTest {
    private static RestaurantProcessor restaurants() {
        return ProcessorTestFixtures.create(List.of(
                new Rating("zebra", "10027", "Pizza", "4", "2"),
                new Rating("Apple", "10030", "Cafe", "4", " 2 "),
                new Rating("Budget", "10027", "Thai", "4", "1"),
                new Rating("Luxury", "10027", "French", "4", "4"),
                new Rating("OUTSIDE", "10001", "Cafe", "4", "1")), List.of());
    }

    private static List<String> names(List<RestaurantSummary> restaurants) {
        return restaurants.stream().map(r -> r.restaurant).collect(Collectors.toList());
    }

    @Test
    void filtersInclusivelyAndSortsDescendingThenAlphabetically() {
        List<RestaurantSummary> results = restaurants().getRestaurantsByPriceLevel("  hArLeM  ", 2);

        assertEquals(List.of("Apple", "zebra", "Budget"), names(results));
        assertEquals("Cafe", results.get(0).cuisine);
        assertEquals("4", results.get(0).rating);
        assertEquals("10030", results.get(0).zip);
        assertEquals("N/A", results.get(0).inspectionScore);
    }

    @Test
    void maximumOfOneIncludesOnlyCheapestRestaurants() {
        assertEquals(List.of("Budget"), names(restaurants().getRestaurantsByPriceLevel("Harlem", 1)));
    }

    @Test
    void maximumOfFourIncludesAllNeighborhoodPriceLevels() {
        assertEquals(List.of("Luxury", "Apple", "zebra", "Budget"),
                names(restaurants().getRestaurantsByPriceLevel("Harlem", 4)));
    }

    @Test
    void noAffordableRestaurantsReturnsEmptyList() {
        RestaurantProcessor p = ProcessorTestFixtures.create(
                List.of(new Rating("Luxury", "10027", "French", "4", "4")), List.of());

        assertTrue(p.getRestaurantsByPriceLevel("Harlem", 1).isEmpty());
    }

    @Test
    void unknownNeighborhoodReturnsEmptyList() {
        assertTrue(restaurants().getRestaurantsByPriceLevel("Unknown", 4).isEmpty());
    }

    @Test
    void unavailablePricesAreExcluded() {
        RestaurantProcessor p = ProcessorTestFixtures.create(List.of(
                new Rating("A", "10027", "Cafe", "4", null),
                new Rating("B", "10027", "Cafe", "4", ""),
                new Rating("C", "10027", "Cafe", "4", "n/a")), List.of());

        assertTrue(p.getRestaurantsByPriceLevel("Harlem", 4).isEmpty());
    }

    @Test
    void nullNeighborhoodThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> restaurants().getRestaurantsByPriceLevel(null, 2));
    }

    @Test
    void blankNeighborhoodThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> restaurants().getRestaurantsByPriceLevel(" ", 2));
    }

    @Test
    void maximumBelowOneThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> restaurants().getRestaurantsByPriceLevel("Unknown", 0));
    }

    @Test
    void maximumAboveFourThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> restaurants().getRestaurantsByPriceLevel("Unknown", 5));
    }

    @Test
    void nonintegerStoredPriceThrowsIllegalStateException() {
        RestaurantProcessor p = ProcessorTestFixtures.create(
                List.of(new Rating("A", "10027", "Cafe", "4", "2.5")), List.of());

        assertThrows(IllegalStateException.class, () -> p.getRestaurantsByPriceLevel("Harlem", 4));
    }

    @Test
    void outOfRangeStoredPriceThrowsIllegalStateException() {
        RestaurantProcessor p = ProcessorTestFixtures.create(
                List.of(new Rating("A", "10027", "Cafe", "4", "5")), List.of());

        assertThrows(IllegalStateException.class, () -> p.getRestaurantsByPriceLevel("Harlem", 4));
    }
}

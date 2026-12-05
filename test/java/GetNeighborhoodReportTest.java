import org.junit.jupiter.api.Test;
import restaurant.common.Inspection;
import restaurant.common.NeighborhoodReport;
import restaurant.common.Rating;
import restaurant.processor.RestaurantProcessor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests for RestaurantProcessor.getNeighborhoodReport (Feature #3). */
class GetNeighborhoodReportTest {
    @Test
    void calculatesAveragesAcrossAllNeighborhoodZipsIgnoringCaseAndWhitespace() {
        RestaurantProcessor p = ProcessorTestFixtures.create(List.of(
                new Rating("A", "10027", "Pizza", "4.5", "1"),
                new Rating("B", "10030", " pizza ", "3.0", "2"),
                new Rating("C", "10027", "Thai", "4.5", "4"),
                new Rating("OUTSIDE", "10001", "Thai", "1.0", "1")), List.of(
                new Inspection("A", "Manhattan", "S1", "10027", "v", "Y", "9", "A", "2026-01-01"),
                new Inspection("B", "Manhattan", "S2", "10030", "v", "Y", "12", "A", "2026-01-01"),
                new Inspection("C", "Manhattan", "S3", "10027", "v", "Y", "20", "B", "2026-01-01"),
                new Inspection("A", "Manhattan", "S1", "10027", "v", "Y", "99", "C", "2025-01-01")));

        NeighborhoodReport report = p.getNeighborhoodReport("  hArLeM  ").orElseThrow();

        assertEquals(3, report.restaurantCount);
        assertEquals(4.0, report.averageReviewRating.orElseThrow(), 1e-9);
        assertEquals(41.0 / 3, report.averageInspectionScore.orElseThrow(), 1e-9);
        assertEquals(7.0 / 3, report.averagePriceLevel.orElseThrow(), 1e-9);
        assertEquals(List.of("Pizza"), report.mostCommonCuisines);
    }

    @Test
    void returnsEveryCuisineTiedForMostCommon() {
        RestaurantProcessor p = ProcessorTestFixtures.create(List.of(
                new Rating("A", "10027", "Pizza", "4", "1"),
                new Rating("B", "10027", "PIZZA", "4", "1"),
                new Rating("C", "10027", "Thai", "4", "1"),
                new Rating("D", "10027", " thai ", "4", "1"),
                new Rating("E", "10027", "Cafe", "4", "1")), List.of());

        assertEquals(List.of("Pizza", "Thai"),
                p.getNeighborhoodReport("Harlem").orElseThrow().mostCommonCuisines);
    }

    @Test
    void unknownNeighborhoodReturnsEmptyOptional() {
        RestaurantProcessor p = ProcessorTestFixtures.create(
                List.of(new Rating("A", "10027", "Pizza", "4", "1")), List.of());

        assertTrue(p.getNeighborhoodReport("Unknown").isEmpty());
    }

    @Test
    void excludesMissingValuesFromEachAverageAndKeepsValidZeroes() {
        RestaurantProcessor p = ProcessorTestFixtures.create(List.of(
                new Rating("A", "10027", null, "0", "2"),
                new Rating("B", "10027", " ", null, null),
                new Rating("C", "10027", "n/a", " ", "N/A")), List.of(
                new Inspection("A", "Manhattan", "S1", "10027", "v", "Y", "0", "A", "2026-01-01"),
                new Inspection("B", "Manhattan", "S2", "10027", "v", "Y", "", "Z", "")));

        NeighborhoodReport report = p.getNeighborhoodReport("Harlem").orElseThrow();

        assertEquals(3, report.restaurantCount);
        assertEquals(0.0, report.averageReviewRating.orElseThrow());
        assertEquals(0.0, report.averageInspectionScore.orElseThrow());
        assertEquals(2.0, report.averagePriceLevel.orElseThrow());
        assertTrue(report.mostCommonCuisines.isEmpty());
    }

    @Test
    void allMissingNumbersProduceUnavailableAverages() {
        RestaurantProcessor p = ProcessorTestFixtures.create(
                List.of(new Rating("A", "10027", "Pizza", "N/A", "")), List.of());

        NeighborhoodReport report = p.getNeighborhoodReport("Harlem").orElseThrow();

        assertEquals(1, report.restaurantCount);
        assertTrue(report.averageReviewRating.isEmpty());
        assertTrue(report.averageInspectionScore.isEmpty());
        assertTrue(report.averagePriceLevel.isEmpty());
    }

    @Test
    void nullNeighborhoodThrowsIllegalArgumentException() {
        RestaurantProcessor p = ProcessorTestFixtures.create(List.of(), List.of());

        assertThrows(IllegalArgumentException.class, () -> p.getNeighborhoodReport(null));
    }

    @Test
    void blankNeighborhoodThrowsIllegalArgumentException() {
        RestaurantProcessor p = ProcessorTestFixtures.create(List.of(), List.of());

        assertThrows(IllegalArgumentException.class, () -> p.getNeighborhoodReport("  "));
    }

    @Test
    void nonnumericReviewRatingThrowsIllegalStateException() {
        RestaurantProcessor p = ProcessorTestFixtures.create(
                List.of(new Rating("A", "10027", "Pizza", "bad", "1")), List.of());

        assertThrows(IllegalStateException.class, () -> p.getNeighborhoodReport("Harlem"));
    }

    @Test
    void negativeInspectionScoreThrowsIllegalStateException() {
        RestaurantProcessor p = ProcessorTestFixtures.create(
                List.of(new Rating("A", "10027", "Pizza", "4", "1")), List.of(
                new Inspection("A", "Manhattan", "S1", "10027", "v", "Y", "-1", "A", "2026-01-01")));

        assertThrows(IllegalStateException.class, () -> p.getNeighborhoodReport("Harlem"));
    }

    @Test
    void nonfiniteReviewRatingThrowsIllegalStateException() {
        RestaurantProcessor p = ProcessorTestFixtures.create(
                List.of(new Rating("A", "10027", "Pizza", "NaN", "1")), List.of());

        assertThrows(IllegalStateException.class, () -> p.getNeighborhoodReport("Harlem"));
    }
}

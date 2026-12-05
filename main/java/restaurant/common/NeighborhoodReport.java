package restaurant.common;

import java.util.List;
import java.util.OptionalDouble;

/** Aggregate data for the UI to display for a nonempty neighborhood. */
public final class NeighborhoodReport {
    public final int restaurantCount;
    public final OptionalDouble averageReviewRating;
    public final OptionalDouble averageInspectionScore;
    public final OptionalDouble averagePriceLevel;
    public final List<String> mostCommonCuisines;

    public NeighborhoodReport(int restaurantCount, OptionalDouble averageReviewRating,
                              OptionalDouble averageInspectionScore, OptionalDouble averagePriceLevel,
                              List<String> mostCommonCuisines) {
        this.restaurantCount = restaurantCount;
        this.averageReviewRating = averageReviewRating;
        this.averageInspectionScore = averageInspectionScore;
        this.averagePriceLevel = averagePriceLevel;
        this.mostCommonCuisines = List.copyOf(mostCommonCuisines);
    }
}

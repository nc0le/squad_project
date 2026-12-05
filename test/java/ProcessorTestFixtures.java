import restaurant.common.Inspection;
import restaurant.common.Rating;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

import java.util.List;

/** In-memory mock readers keep Processor tests independent of CSV files. */
final class ProcessorTestFixtures {
    private ProcessorTestFixtures() {}

    static RestaurantProcessor create(List<Rating> ratings, List<Inspection> inspections) {
        return new RestaurantProcessor(new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return ratings;
            }
        }, new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return inspections;
            }
        }, new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return List.of(new ZipCode("Manhattan", "Harlem", "10027"),
                        new ZipCode("Manhattan", "Harlem", " 10030 "),
                        new ZipCode("Manhattan", "Chelsea", "10001"));
            }
        });
    }
}

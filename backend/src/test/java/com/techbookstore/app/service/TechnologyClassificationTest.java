package com.techbookstore.app.service;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TechnologyClassificationTest {
    @ParameterizedTest
    @CsvSource({
        "JavaScript, JAVA, JAVA, STABLE",
        "Java and Python, JAVA, JAVA, HIGH_DEMAND",
        "Training for developers, OTHER, AI_ML, HIGH_DEMAND",
        "Machine learning, OTHER, AI_ML, HIGH_DEMAND",
        "Database basics, OTHER, DATABASE, STABLE",
        "Cloud architecture, OTHER, CLOUD, HIGH_DEMAND",
        "Docker, OTHER, GENERAL, HIGH_DEMAND",
        "Spring, OTHER, GENERAL, STABLE",
        "Legacy jQuery, OTHER, GENERAL, DECLINING",
        "Algorithms, OTHER, GENERAL, UNKNOWN"
    })
    void preservesEachConsumersPrecedenceAndFallback(String title, String analytics, String ordering,
                                                     TechnologyClassification.Trend obsolescence) {
        assertEquals(analytics, TechnologyClassification.analyticsCategory(title));
        assertEquals(ordering, TechnologyClassification.orderingCategory(title));
        assertEquals(obsolescence, TechnologyClassification.obsolescenceTrend(title));
    }
}

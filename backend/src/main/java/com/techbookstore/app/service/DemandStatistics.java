package com.techbookstore.app.service;

import com.techbookstore.app.entity.Order;
import com.techbookstore.app.entity.OrderItem;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

final class DemandStatistics {
    private DemandStatistics() {
    }

    static IntStream quantitiesForBook(List<Order> orders, Long bookId) {
        return orders.stream()
            .flatMap(order -> order.getOrderItems().stream())
            .filter(item -> item.getBook().getId().equals(bookId))
            .mapToInt(OrderItem::getQuantity);
    }

    static double mean(IntStream observations) {
        return observations.average().orElse(0.0);
    }

    static double mean(double[] observations, double emptyMean) {
        return Arrays.stream(observations).average().orElse(emptyMean);
    }

    static double populationStandardDeviation(double[] observations, double mean) {
        double variance = Arrays.stream(observations)
            .map(value -> Math.pow(value - mean, 2))
            .average()
            .orElse(0.0);
        return Math.sqrt(variance);
    }

    static double coefficientOfVariation(double[] observations, double mean) {
        return mean == 0.0 ? 0.0 : populationStandardDeviation(observations, mean) / mean;
    }
}

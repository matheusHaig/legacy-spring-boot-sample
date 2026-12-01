package com.techbookstore.app.service;

import com.techbookstore.app.dto.PredictionDto;
import com.techbookstore.app.entity.Book;
import com.techbookstore.app.entity.DemandForecast;
import com.techbookstore.app.entity.ForecastAccuracy;
import com.techbookstore.app.repository.DemandForecastRepository;
import com.techbookstore.app.repository.BookRepository;
import com.techbookstore.app.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Advanced Demand Forecasting Service with 5 algorithms
 * 5つのアルゴリズムを使用した高度な需要予測サービス
 */
@Service
@Transactional
public class DemandForecastService {

    private static final Logger logger = LoggerFactory.getLogger(DemandForecastService.class);

    private final DemandForecastRepository demandForecastRepository;
    private final BookRepository bookRepository;
    private final OrderRepository orderRepository;
    
    public DemandForecastService(DemandForecastRepository demandForecastRepository, BookRepository bookRepository, OrderRepository orderRepository) {
        this.demandForecastRepository = demandForecastRepository;
        this.bookRepository = bookRepository;
        this.orderRepository = orderRepository;
    }

    /**
     * Generate demand forecast using all available algorithms
     * 全てのアルゴリズムを使用して需要予測を生成
     */
    public List<DemandForecast> generateForecast(Long bookId, LocalDate forecastDate, int periodMonths) {

        if (bookId == null || forecastDate == null) {
            throw new IllegalArgumentException(
                    "Book ID and forecast date are required");
        }

        logger.info("Generating demand forecast for book {} for {} months starting from {}", bookId, periodMonths, forecastDate);
        
        Book book = bookRepository.findById(bookId)
            .orElseThrow(() -> new RuntimeException("Book not found: " + bookId));

        List<DemandForecast> forecasts = new ArrayList<>();
        
        // 1. Moving Average
        DemandForecast movingAverage = calculateMovingAverage(book, forecastDate, periodMonths);
        forecasts.add(movingAverage);
        
        // 2. Exponential Smoothing
        Map<LocalDate, Integer> monthlyDemand = getMonthlyDemandData(bookId, forecastDate);
        DemandForecast exponentialSmoothing = calculateExponentialSmoothing(book, forecastDate, periodMonths, monthlyDemand);
        forecasts.add(exponentialSmoothing);
        
        // 3. Linear Regression
        DemandForecast linearRegression = calculateLinearRegression(book, forecastDate, periodMonths, monthlyDemand);
        forecasts.add(linearRegression);
        
        // 4. Seasonal Adjustment
        DemandForecast seasonalAdjustment = calculateSeasonalAdjustment(book, forecastDate, movingAverage);
        forecasts.add(seasonalAdjustment);
        
        // 5. Ensemble Forecast
        DemandForecast ensembleForecast = calculateEnsembleForecast(forecasts, book, forecastDate);
        forecasts.add(ensembleForecast);
        
        // Save all forecasts
        forecasts = demandForecastRepository.saveAll(forecasts);
        
        logger.info("Generated {} forecasts for book {}", forecasts.size(), bookId);
        return forecasts;
    }

    /**
     * 1. Moving Average Algorithm - 移動平均法
     */
    private DemandForecast calculateMovingAverage(Book book, LocalDate forecastDate, int periodMonths) {
        LocalDate startDate = forecastDate.minusMonths(6); // Use last 6 months
        double averageDemand = orderRepository.averageItemQuantityByBookIdAndOrderDateBetween(
            book.getId(), startDate.atStartOfDay(), forecastDate.atStartOfDay()).orElse(0.0);
        
        int predictedDemand = Math.max(1, (int) Math.round(averageDemand * periodMonths));
        
        return new DemandForecast(book, forecastDate, predictedDemand, "MOVING_AVERAGE", 0.70);
    }

    /**
     * 2. Exponential Smoothing Algorithm - 指数平滑法
     */
    private DemandForecast calculateExponentialSmoothing(Book book, LocalDate forecastDate, int periodMonths,
                                                         Map<LocalDate, Integer> monthlyDemand) {
        double alpha = 0.3; // Smoothing factor
        
        if (monthlyDemand.isEmpty()) {
            return new DemandForecast(book, forecastDate, 1, "EXPONENTIAL_SMOOTHING", 0.60);
        }
        
        // Apply exponential smoothing
        double smoothedValue = DemandStatistics.mean(monthlyDemand.values().stream().mapToInt(Integer::intValue));
        
        for (Integer demand : monthlyDemand.values()) {
            smoothedValue = alpha * demand + (1 - alpha) * smoothedValue;
        }
        
        int predictedDemand = Math.max(1, (int) Math.round(smoothedValue * periodMonths));
        
        return new DemandForecast(book, forecastDate, predictedDemand, "EXPONENTIAL_SMOOTHING", 0.75);
    }

    /**
     * 3. Linear Regression Algorithm - 線形回帰
     */
    private DemandForecast calculateLinearRegression(Book book, LocalDate forecastDate, int periodMonths,
                                                     Map<LocalDate, Integer> monthlyDemand) {
        
        if (monthlyDemand.size() < 3) {
            return new DemandForecast(book, forecastDate, 1, "LINEAR_REGRESSION", 0.50);
        }
        
        // Simple linear regression calculation
        List<LocalDate> dates = new ArrayList<>(monthlyDemand.keySet());
        dates.sort(LocalDate::compareTo);
        
        double sumX = 0, sumY = 0, sumXY = 0, sumX2 = 0;
        int n = dates.size();
        
        for (int i = 0; i < n; i++) {
            double x = i + 1; // Time index
            double y = monthlyDemand.get(dates.get(i));
            sumX += x;
            sumY += y;
            sumXY += x * y;
            sumX2 += x * x;
        }
        
        double slope = (n * sumXY - sumX * sumY) / (n * sumX2 - sumX * sumX);
        double intercept = (sumY - slope * sumX) / n;
        
        // Predict for next period
        double nextX = n + periodMonths;
        double prediction = slope * nextX + intercept;
        
        int predictedDemand = Math.max(1, (int) Math.round(prediction));
        
        return new DemandForecast(book, forecastDate, predictedDemand, "LINEAR_REGRESSION", 0.65);
    }

    /**
     * 4. Seasonal Adjustment Algorithm - 季節性調整
     */
    private DemandForecast calculateSeasonalAdjustment(Book book, LocalDate forecastDate, DemandForecast baseForecast) {
        BigDecimal seasonalFactor = SeasonalAnalysisService.forecastMultiplier(forecastDate.getMonth());
        
        int adjustedDemand = BigDecimal.valueOf(baseForecast.getPredictedDemand())
            .multiply(seasonalFactor)
            .setScale(0, RoundingMode.HALF_UP)
            .intValue();
        
        return new DemandForecast(book, forecastDate, Math.max(1, adjustedDemand), "SEASONAL_ADJUSTED", 0.80);
    }

    /**
     * 5. Ensemble Forecast - アンサンブル予測
     */
    private DemandForecast calculateEnsembleForecast(List<DemandForecast> forecasts, Book book, LocalDate forecastDate) {
        // Weighted average based on algorithm confidence
        Map<String, Double> weights = new HashMap<>();
        weights.put("MOVING_AVERAGE", 0.25);
        weights.put("EXPONENTIAL_SMOOTHING", 0.30);
        weights.put("LINEAR_REGRESSION", 0.25);
        weights.put("SEASONAL_ADJUSTED", 0.20);
        
        double weightedSum = 0.0;
        double totalWeight = 0.0;
        
        for (DemandForecast forecast : forecasts) {
            String algorithm = forecast.getAlgorithm();
            if (weights.containsKey(algorithm)) {
                double weight = weights.get(algorithm);
                weightedSum += forecast.getPredictedDemand() * weight;
                totalWeight += weight;
            }
        }
        
        int ensemblePrediction = totalWeight > 0 
            ? (int) Math.round(weightedSum / totalWeight)
            : 1;
        
        return new DemandForecast(book, forecastDate, Math.max(1, ensemblePrediction), "ENSEMBLE", 0.85);
    }

    /**
     * Helper method to get monthly demand data
     */
    private Map<LocalDate, Integer> getMonthlyDemandData(Long bookId, LocalDate forecastDate) {
        var start = forecastDate.minusMonths(12).atStartOfDay();
        var end = forecastDate.atStartOfDay();
        Map<Long, List<OrderRepository.OrderItemDemand>> itemsByOrder = orderRepository
            .findItemQuantitiesByBookIdAndOrderDateBetween(bookId, start, end).stream()
            .collect(Collectors.groupingBy(OrderRepository.OrderItemDemand::getOrderId));
        if (itemsByOrder.isEmpty()) {
            return Map.of();
        }

        // Smoothing depends on the month map's traversal order. Keep the original
        // order scan and grouping while reading the matching item quantities in bulk.
        return orderRepository.findByOrderDateBetween(start, end).stream()
            .flatMap(order -> {
                LocalDate month = order.getOrderDate().toLocalDate().withDayOfMonth(1);
                return itemsByOrder.getOrDefault(order.getId(), List.of()).stream()
                    .map(item -> new MonthlyObservation(month, item.getQuantity()));
            })
            .collect(Collectors.groupingBy(MonthlyObservation::month,
                Collectors.summingInt(MonthlyObservation::quantity)));
    }

    private record MonthlyObservation(LocalDate month, int quantity) {}

    /**
     * Evaluate forecast accuracy
     */
    @Transactional(readOnly = true)
    public ForecastAccuracy evaluateAccuracy(String algorithm, LocalDate fromDate, LocalDate toDate) {

        if (algorithm == null || fromDate == null || toDate == null) {
            throw new IllegalArgumentException(
                    "Algorithm and evaluation dates are required");
        }

        logger.info("Evaluating accuracy for algorithm {} from {} to {}", algorithm, fromDate, toDate);
        
        List<DemandForecast> forecasts = demandForecastRepository.findByAlgorithmAndForecastDate(algorithm, fromDate);
        
        if (forecasts.isEmpty()) {
            return new ForecastAccuracy(algorithm, BigDecimal.ZERO, BigDecimal.valueOf(100), BigDecimal.ZERO, fromDate, toDate);
        }
        
        Map<Long, Integer> actualDemand = getTotalDemand(
            forecasts.stream().map(f -> f.getBook().getId()).distinct().toList(),
            fromDate.withDayOfMonth(1), fromDate.withDayOfMonth(fromDate.lengthOfMonth()));
        List<Integer> errors = forecasts.stream()
            .map(f -> f.getPredictedDemand() - actualDemand.getOrDefault(f.getBook().getId(), 0))
            .toList();
        double totalError = errors.stream().mapToDouble(error -> Math.abs(error)).sum();
        
        double mae = totalError / forecasts.size();
        double mape = forecasts.stream()
            .mapToDouble(f -> {
                int actual = actualDemand.getOrDefault(f.getBook().getId(), 0);
                return actual > 0 ? Math.abs(f.getPredictedDemand() - actual) / (double) actual * 100 : 0;
            })
            .average()
            .orElse(0.0);
        
        double rmse = Math.sqrt(errors.stream()
            .mapToDouble(error -> Math.pow(error, 2))
            .average()
            .orElse(0.0));
        
        return new ForecastAccuracy(
            algorithm,
            BigDecimal.valueOf(mae).setScale(2, RoundingMode.HALF_UP),
            BigDecimal.valueOf(mape).setScale(2, RoundingMode.HALF_UP),
            BigDecimal.valueOf(rmse).setScale(2, RoundingMode.HALF_UP),
            fromDate,
            toDate
        );
    }

    /**
     * Generate ensemble forecasts for integrated analysis
     * Simplified method for Phase 4 integration
     */
    @Transactional(readOnly = true)
    public List<PredictionDto.DemandPrediction> generateEnsembleForecasts(Integer horizonDays) {
        if (horizonDays == null) {
             throw new IllegalArgumentException(
                    "Forecast horizon is required");
        }
          
        logger.info("Generating ensemble forecasts for {} days horizon", horizonDays);
        
        List<PredictionDto.DemandPrediction> results = new ArrayList<>();
        List<Book> books = bookRepository.findAllWithPublisher();
        
        LocalDate today = LocalDate.now();
        LocalDate forecastDate = today.plusDays(horizonDays);
        Map<Long, Integer> totalDemand = getTotalDemand(
            books.stream().map(Book::getId).toList(), today.minusDays(90), today);
        
        for (Book book : books) {
            try {
                // Simplified forecast calculation
                PredictionDto.DemandPrediction forecast =
                    new PredictionDto.DemandPrediction();
                forecast.setBookId(book.getId());
                forecast.setBookTitle(book.getTitle());
                forecast.setForecastDate(forecastDate);
                forecast.setHorizon(horizonDays);
                forecast.setAlgorithm("ENSEMBLE");
                
                // Simple forecast based on average demand
                int averageDemand = Math.max(1, totalDemand.getOrDefault(book.getId(), 0) / 3);
                forecast.setForecastedDemand(averageDemand);
                forecast.setConfidenceLevel(BigDecimal.valueOf(75.0)); // Default confidence
                
                // Set bounds
                forecast.setUpperBound(BigDecimal.valueOf(averageDemand * 1.2));
                forecast.setLowerBound(BigDecimal.valueOf(averageDemand * 0.8));
                
                results.add(forecast);
                
            } catch (Exception e) {
                logger.warn("Failed to generate forecast for book {}: {}", book.getId(), e.getMessage());
            }
        }
        
        return results;
    }
    
    private Map<Long, Integer> getTotalDemand(List<Long> bookIds, LocalDate startDate, LocalDate endDate) {
        if (bookIds.isEmpty()) {
            return Map.of();
        }
        return orderRepository.sumQuantityByBookIdsAndOrderDateBetween(
                bookIds, startDate.atStartOfDay(), endDate.atTime(23, 59, 59))
            .stream()
            .collect(Collectors.toMap(OrderRepository.BookDemand::getBookId, row -> row.getQuantity().intValue()));
    }
}

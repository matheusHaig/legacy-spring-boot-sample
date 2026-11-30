package com.techbookstore.app.config;

import com.techbookstore.app.dto.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.cache.support.NullValue;
import org.springframework.data.redis.cache.RedisCache;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.SerializationException;

import java.io.Serializable;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.mock;

class RedisCacheSerializationTest {
    private RedisCacheManager manager;

    @BeforeEach
    void setUp() {
        manager = (RedisCacheManager) new IntegratedCacheConfiguration()
            .redisCacheManager(mock(RedisConnectionFactory.class));
        manager.afterPropertiesSet();
    }

    @ParameterizedTest
    @CsvSource({"baseInventoryReport,5", "advancedAnalysis,15", "forecastAnalysis,30",
        "integratedAnalysis,10", "performanceMetrics,2", "dashboardData,1", "dynamicCache,5"})
    void everyEffectiveCacheUsesJsonAndPreservesPolicies(String name, long minutes) {
        RedisCacheConfiguration config = configuration(name);
        RedisCacheConfiguration original = RedisCacheConfiguration.defaultCacheConfig();
        assertThat(config.getTtl()).isEqualTo(Duration.ofMinutes(minutes));
        assertThat(config.usePrefix()).isTrue();
        assertThat(config.getKeyPrefixFor(name)).isEqualTo(original.getKeyPrefixFor(name));
        assertThat(config.getAllowCacheNullValues()).isEqualTo(!name.equals("dynamicCache"));
        assertThat(config.getKeySerializationPair().read(config.getKeySerializationPair().write("key")))
            .isEqualTo("key");
        assertThat(config.getKeySerializationPair().write("key").array())
            .isEqualTo("key".getBytes(StandardCharsets.UTF_8));

        BookDto value = book();
        assertThat(value).isNotInstanceOf(Serializable.class);
        ByteBuffer bytes = config.getValueSerializationPair().write(value);
        assertThat(StandardCharsets.UTF_8.decode(bytes.duplicate()).toString())
            .startsWith("{").contains("@class", "com.techbookstore.app.dto.BookDto");
        assertThat(config.getValueSerializationPair().read(bytes))
            .isInstanceOf(BookDto.class).usingRecursiveComparison().isEqualTo(value);
    }

    @Test
    void collectionsRetainDtoTypesMoneyAndDates() {
        for (List<BookDto> books : List.of(new ArrayList<>(List.of(book())),
                Arrays.asList(book()), List.of(book()), Collections.singletonList(book()))) {
            Object result = roundTrip(books);
            assertThat(result).isInstanceOf(List.class);
            assertThat((List<?>) result).hasSize(1);
            assertThat(((List<?>) result).getFirst()).isInstanceOf(BookDto.class)
                .usingRecursiveComparison().isEqualTo(book());
        }
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("amount", new BigDecimal("123456789012345.6700"));
        values.put("date", LocalDate.of(2026, 11, 30));
        values.put("timestamp", LocalDateTime.of(2026, 11, 30, 12, 34, 56, 123456789));
        values.put("count", 7L);
        values.put("books", List.of(book()));
        assertThat(roundTrip(values)).usingRecursiveComparison().isEqualTo(values);
        assertThat(roundTrip(List.of())).isEqualTo(List.of());
        assertThat(roundTrip(Set.of("a", "b"))).isEqualTo(Set.of("a", "b"));
        assertThat(roundTrip(Map.of("amount", new BigDecimal("10.00"))))
            .isEqualTo(Map.of("amount", new BigDecimal("10.00")));
    }

    @Test
    void actualIntegratedAndDashboardPayloadsRoundTrip() {
        IntegratedAnalysisResult analysis = new IntegratedAnalysisResult("analysis-1");
        analysis.setAnalysisTimestamp(LocalDateTime.of(2026, 11, 30, 12, 34, 56, 123456789));
        analysis.setBaseReport(new InventoryReportDto(LocalDate.of(2026, 11, 30), 1, 0, 0,
            new BigDecimal("100.50")));
        var forecast = new IntegratedAnalysisResult.ForecastingData();
        forecast.setForecastAccuracy(Map.of("category", new BigDecimal("0.9500")));
        analysis.setForecasting(forecast);
        assertThat(roundTrip(analysis)).isInstanceOf(IntegratedAnalysisResult.class)
            .usingRecursiveComparison().isEqualTo(analysis);

        var dashboard = new IntegratedPayloads.RealtimeDashboard();
        dashboard.inventorySummary = analysis.getBaseReport();
        dashboard.kpis = new IntegratedPayloads.DashboardKpis();
        dashboard.kpis.totalValue = new BigDecimal("100.50");
        dashboard.generated_at = analysis.getAnalysisTimestamp();
        dashboard.trends = List.of(new IntegratedPayloads.QuickTrend());
        assertThat(roundTrip(dashboard)).isInstanceOf(IntegratedPayloads.RealtimeDashboard.class)
            .usingRecursiveComparison().isEqualTo(dashboard);
    }

    @Test
    void rootMoneyDatesAndLongValuesRetainTheirTypes() {
        for (Object value : List.of(new BigDecimal("123.4500"), 7L,
                LocalDate.of(2026, 11, 30), LocalDateTime.of(2026, 11, 30, 12, 34, 56, 123456789))) {
            assertThat(roundTrip(value)).isExactlyInstanceOf(value.getClass()).isEqualTo(value);
        }
    }

    @Test
    void namedCacheNullSentinelIsPreserved() {
        assertThat(roundTrip(NullValue.INSTANCE)).isInstanceOf(NullValue.class);
    }

    @Test
    void unapprovedPolymorphicTypesAreRejectedAtRootAndInsideContainers() {
        for (String payload : List.of(
                "{\"@class\":\"java.io.File\",\"path\":\"untrusted\"}",
                "[\"java.util.PriorityQueue\",[]]",
                "[\"java.util.ArrayList\",[{\"@class\":\"java.io.File\",\"path\":\"untrusted\"}]]")) {
            assertThatThrownBy(() -> configuration("integratedAnalysis").getValueSerializationPair()
                .read(ByteBuffer.wrap(payload.getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(SerializationException.class).hasMessageContaining("denied resolution");
        }
    }

    private RedisCacheConfiguration configuration(String name) {
        return ((RedisCache) Objects.requireNonNull(manager.getCache(name))).getCacheConfiguration();
    }

    private Object roundTrip(Object value) {
        var pair = configuration("integratedAnalysis").getValueSerializationPair();
        return pair.read(pair.write(value));
    }

    private BookDto book() {
        BookDto book = new BookDto();
        book.setId(7L);
        book.setTitle("Redis caching");
        book.setSellingPrice(new BigDecimal("123.4500"));
        book.setPublicationDate(LocalDate.of(2026, 11, 30));
        return book;
    }
}

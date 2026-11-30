package com.techbookstore.app.config;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.Annotated;
import com.fasterxml.jackson.databind.introspect.JacksonAnnotationIntrospector;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Cache configuration for Phase 4 integrated analysis
 * Provides different TTL configurations for different analysis types
 * Uses Redis when available, falls back to simple caching for tests
 */
@Configuration
@EnableCaching
public class IntegratedCacheConfiguration {
    
    @Bean
    @Primary
    @ConditionalOnBean(RedisConnectionFactory.class)
    @ConditionalOnProperty(name = "spring.cache.type", havingValue = "redis", matchIfMissing = true)
    public CacheManager redisCacheManager(RedisConnectionFactory connectionFactory) {
        RedisCacheConfiguration jsonConfiguration = jsonCacheConfiguration();
        RedisCacheManager.RedisCacheManagerBuilder builder = RedisCacheManager
            .builder(connectionFactory)
            .cacheDefaults(jsonConfiguration.entryTtl(Duration.ofMinutes(5)).disableCachingNullValues());
        
        // Phase 4 integrated cache configurations with different TTLs
        Map<String, RedisCacheConfiguration> cacheConfigurations = new HashMap<>();
        
        // Base inventory reports (Phase 1) - 5 minutes cache
        cacheConfigurations.put("baseInventoryReport", 
            jsonConfiguration.entryTtl(Duration.ofMinutes(5)));
        
        // Advanced analysis (Phase 2) - 15 minutes cache
        cacheConfigurations.put("advancedAnalysis", 
            jsonConfiguration.entryTtl(Duration.ofMinutes(15)));
        
        // Forecast analysis (Phase 3) - 30 minutes cache
        cacheConfigurations.put("forecastAnalysis", 
            jsonConfiguration.entryTtl(Duration.ofMinutes(30)));
        
        // Integrated analysis (Phase 4) - 10 minutes cache
        cacheConfigurations.put("integratedAnalysis", 
            jsonConfiguration.entryTtl(Duration.ofMinutes(10)));
        
        // Performance metrics - 2 minutes cache
        cacheConfigurations.put("performanceMetrics", 
            jsonConfiguration.entryTtl(Duration.ofMinutes(2)));
        
        // Dashboard data - 1 minute cache for real-time feel
        cacheConfigurations.put("dashboardData", 
            jsonConfiguration.entryTtl(Duration.ofMinutes(1)));
        
        return builder.withInitialCacheConfigurations(cacheConfigurations).build();
    }
    
    @Bean
    @ConditionalOnProperty(name = "spring.cache.type", havingValue = "simple")
    public CacheManager simpleCacheManager() {
        // Simple cache manager for test environments
        ConcurrentMapCacheManager cacheManager = new ConcurrentMapCacheManager();
        cacheManager.setCacheNames(java.util.Arrays.asList(
            "baseInventoryReport",
            "advancedAnalysis", 
            "forecastAnalysis",
            "integratedAnalysis",
            "performanceMetrics",
            "dashboardData"
        ));
        return cacheManager;
    }
    
    private RedisCacheConfiguration jsonCacheConfiguration() {
        // Only cache DTOs and the JDK value/container types used by these payloads.
        // Do not enable unrestricted polymorphic deserialization on the API mapper.
        BasicPolymorphicTypeValidator types = BasicPolymorphicTypeValidator.builder()
            .allowIfSubType("com.techbookstore.app.dto.")
            .allowIfSubType(Pattern.compile("java\\.util\\.(ArrayList|LinkedList|HashMap|LinkedHashMap|"
                + "TreeMap|HashSet|LinkedHashSet|TreeSet|Arrays\\$ArrayList|"
                + "Collections\\$(EmptyList|EmptySet|EmptyMap|SingletonList|SingletonSet|SingletonMap)|"
                + "ImmutableCollections\\$(List12|ListN|Set12|SetN|Map1|MapN))"))
            .allowIfSubType(Pattern.compile("java\\.lang\\.(Long|Integer|Short|Byte|Float|Double|Boolean|String)"))
            .allowIfSubType(Pattern.compile("java\\.math\\.(BigDecimal|BigInteger)"))
            .allowIfSubType(Pattern.compile("java\\.time\\.(LocalDate|LocalDateTime|LocalTime|Instant|"
                + "OffsetDateTime|OffsetTime|ZonedDateTime|Year|YearMonth|MonthDay|Duration|Period)"))
            .allowIfSubType(org.springframework.cache.support.NullValue.class)
            .build();
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        // HTTP date formats can truncate nanoseconds; cache values must retain their precision.
        mapper.setAnnotationIntrospector(new JacksonAnnotationIntrospector() {
            @Override
            public JsonFormat.Value findFormat(Annotated annotated) {
                return JsonFormat.Value.empty();
            }
        });
        // Include final values too: cache reads use Object, including immutable collections and dates.
        mapper.activateDefaultTypingAsProperty(types, ObjectMapper.DefaultTyping.EVERYTHING, "@class");
        GenericJackson2JsonRedisSerializer.registerNullValueSerializer(mapper, "@class");

        return RedisCacheConfiguration.defaultCacheConfig()
            .serializeKeysWith(RedisSerializationContext.SerializationPair
                .fromSerializer(new StringRedisSerializer()))
            .serializeValuesWith(RedisSerializationContext.SerializationPair
                .fromSerializer(new GenericJackson2JsonRedisSerializer(mapper,
                    // Read through Object so all type hints are validated and consumed, including Map.of().
                    (objectMapper, source, type) -> objectMapper.readValue(source, Object.class),
                    ObjectMapper::writeValueAsBytes)));
    }
}

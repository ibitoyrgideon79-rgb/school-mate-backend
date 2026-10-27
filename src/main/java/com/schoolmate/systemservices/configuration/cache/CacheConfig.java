package com.schoolmate.systemservices.configuration.cache;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.List;

/**
 * Configures near-cache in-memory Caffeine cache for high-frequency, rarely-changing
 * tenant setup data (classes, sessions, terms, school configurations).
 */
@Configuration
@EnableCaching
public class CacheConfig {

    public static final String SESSIONS_CACHE = "schoolSessions";
    public static final String TERMS_CACHE = "schoolTerms";
    public static final String CLASSES_CACHE = "schoolClasses";
    public static final String ARMS_CACHE = "schoolArms";
    public static final String SUBJECTS_CACHE = "schoolSubjects";
    public static final String SCHOOL_DETAILS_CACHE = "schoolDetails";

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager();
        manager.setCacheNames(List.of(
                SESSIONS_CACHE,
                TERMS_CACHE,
                CLASSES_CACHE,
                ARMS_CACHE,
                SUBJECTS_CACHE,
                SCHOOL_DETAILS_CACHE
        ));
        manager.setCaffeine(Caffeine.newBuilder()
                .maximumSize(5000)
                .expireAfterWrite(Duration.ofMinutes(15))
                .recordStats());
        return manager;
    }
}

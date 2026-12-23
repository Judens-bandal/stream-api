package com.stream.stream.common.caching;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(InfoCacheProperties.class)
public class InfoCacheConfiguration {

    @Bean
    public CacheManager cacheManager(InfoCacheProperties properties) {
        if (properties.getDefaultTtl() == null || properties.getDefaultTtl().isZero()
                || properties.getDefaultTtl().isNegative() || properties.getDefaultMaxSize() <= 0) {
            throw new IllegalArgumentException("Cache TTL and maximum size must be positive");
        }
        Caffeine<Object, Object> builder = Caffeine.newBuilder()
                .expireAfterWrite(properties.getDefaultTtl())
                .maximumSize(properties.getDefaultMaxSize());
        if (properties.isRecordStats()) {
            builder.recordStats();
        }
        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(List.of(new CaffeineCache("infoCache", builder.build(), false)));
        return manager;
    }
}

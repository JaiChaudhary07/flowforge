package com.flowforge.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;

@Configuration
public class RedisStreamConfig {

    private final StringRedisTemplate redisTemplate;

    @Value("${flowforge.streams.high}") private String highStream;
    @Value("${flowforge.streams.default}") private String defaultStream;
    @Value("${flowforge.streams.low}") private String lowStream;
    @Value("${flowforge.streams.consumer-group}") private String consumerGroup;

    public RedisStreamConfig(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @PostConstruct
    public void initConsumerGroups() {
        List<String> streams = List.of(highStream, defaultStream, lowStream);
        for (String stream : streams) {
            try {
                redisTemplate.opsForStream().createGroup(stream, ReadOffset.from("0"), consumerGroup);
            } catch (Exception ignored) {
                // Stream or group already exists
            }
        }
    }
}
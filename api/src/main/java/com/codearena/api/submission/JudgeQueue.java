package com.codearena.api.submission;

import java.util.Map;
import java.util.UUID;
import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class JudgeQueue {

    public static final String STREAM = "judge-jobs";

    private final StringRedisTemplate redis;

    public JudgeQueue(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public RecordId enqueue(UUID submissionId) {
        return redis.opsForStream().add(STREAM, Map.of("submissionId", submissionId.toString()));
    }
}

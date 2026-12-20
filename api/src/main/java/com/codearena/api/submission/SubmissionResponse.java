package com.codearena.api.submission;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

public record SubmissionResponse(
        UUID id,
        String problemSlug,
        String language,
        String status,
        String verdict,
        Integer runtimeMs,
        Integer memoryKb,
        Instant createdAt,
        Instant judgedAt
) {
    static SubmissionResponse from(Submission submission) {
        return new SubmissionResponse(
                submission.getId(),
                submission.getProblemSlug(),
                submission.getLanguage().name().toLowerCase(Locale.ROOT),
                submission.getStatus().name(),
                submission.getVerdict() == null ? null : submission.getVerdict().name(),
                submission.getRuntimeMs(),
                submission.getMemoryKb(),
                submission.getCreatedAt(),
                submission.getJudgedAt()
        );
    }
}

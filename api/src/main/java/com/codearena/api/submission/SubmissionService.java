package com.codearena.api.submission;

import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SubmissionService {

    private final SubmissionRepository repository;
    private final JudgeQueue queue;

    public SubmissionService(SubmissionRepository repository, JudgeQueue queue) {
        this.repository = repository;
        this.queue = queue;
    }

    public Submission create(CreateSubmissionRequest request) {
        Language language = Language.valueOf(request.language().toUpperCase(Locale.ROOT));
        // Save first, THEN enqueue, so the worker can always find the row
        Submission saved = repository.save(new Submission(request.problemSlug(), language, request.sourceCode()));
        queue.enqueue(saved.getId());
        return saved;
    }

    public Submission get(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Submission not found"));
    }
}

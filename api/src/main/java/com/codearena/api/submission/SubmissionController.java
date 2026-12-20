package com.codearena.api.submission;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/submissions")
public class SubmissionController {

    private final SubmissionService service;

    public SubmissionController(SubmissionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public SubmissionResponse create(@Valid @RequestBody CreateSubmissionRequest request) {
        return SubmissionResponse.from(service.create(request));
    }

    @GetMapping("/{id}")
    public SubmissionResponse get(@PathVariable UUID id) {
        return SubmissionResponse.from(service.get(id));
    }
}

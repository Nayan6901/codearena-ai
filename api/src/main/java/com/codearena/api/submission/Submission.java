package com.codearena.api.submission;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "submissions")
public class Submission {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String problemSlug;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Language language;

    @Column(nullable = false, columnDefinition = "text")
    private String sourceCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubmissionStatus status;

    @Enumerated(EnumType.STRING)
    private Verdict verdict;

    private Integer runtimeMs;
    private Integer memoryKb;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant judgedAt;

    protected Submission() {
        // required by JPA
    }

    public Submission(String problemSlug, Language language, String sourceCode) {
        this.problemSlug = problemSlug;
        this.language = language;
        this.sourceCode = sourceCode;
        this.status = SubmissionStatus.QUEUED;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getProblemSlug() { return problemSlug; }
    public Language getLanguage() { return language; }
    public String getSourceCode() { return sourceCode; }
    public SubmissionStatus getStatus() { return status; }
    public Verdict getVerdict() { return verdict; }
    public Integer getRuntimeMs() { return runtimeMs; }
    public Integer getMemoryKb() { return memoryKb; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getJudgedAt() { return judgedAt; }
}

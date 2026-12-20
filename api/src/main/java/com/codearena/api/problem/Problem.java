package com.codearena.api.problem;

import jakarta.persistence.*;

@Entity
@Table(name = "problems")
public class Problem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String statement;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Difficulty difficulty;

    @Column(nullable = false)
    private int timeLimitMs;

    @Column(nullable = false)
    private int memoryLimitMb;

    protected Problem() {
        // required by JPA
    }

    public Problem(String slug, String title, String statement, Difficulty difficulty,
                   int timeLimitMs, int memoryLimitMb) {
        this.slug = slug;
        this.title = title;
        this.statement = statement;
        this.difficulty = difficulty;
        this.timeLimitMs = timeLimitMs;
        this.memoryLimitMb = memoryLimitMb;
    }

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public String getTitle() { return title; }
    public String getStatement() { return statement; }
    public Difficulty getDifficulty() { return difficulty; }
    public int getTimeLimitMs() { return timeLimitMs; }
    public int getMemoryLimitMb() { return memoryLimitMb; }
}

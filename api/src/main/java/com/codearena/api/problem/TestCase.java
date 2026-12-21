package com.codearena.api.problem;

import jakarta.persistence.*;

@Entity
@Table(
    name = "test_cases",
    uniqueConstraints = @UniqueConstraint(columnNames = {"problem_id", "ordinal"})
)
public class TestCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Many test cases -> one problem. LAZY = don't load the Problem unless we ask for it.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "problem_id", nullable = false)
    private Problem problem;

    @Column(nullable = false, columnDefinition = "text")
    private String input;

    @Column(nullable = false, columnDefinition = "text")
    private String expectedOutput;

    // true = shown to users as an example; false = hidden test
    @Column(nullable = false)
    private boolean sample;

    // run order: 1, 2, 3 ...
    @Column(nullable = false)
    private int ordinal;

    protected TestCase() {
        // required by JPA
    }

    public TestCase(Problem problem, String input, String expectedOutput,
                    boolean sample, int ordinal) {
        this.problem = problem;
        this.input = input;
        this.expectedOutput = expectedOutput;
        this.sample = sample;
        this.ordinal = ordinal;
    }

    public Long getId() { return id; }
    public Problem getProblem() { return problem; }
    public String getInput() { return input; }
    public String getExpectedOutput() { return expectedOutput; }
    public boolean isSample() { return sample; }
    public int getOrdinal() { return ordinal; }
}

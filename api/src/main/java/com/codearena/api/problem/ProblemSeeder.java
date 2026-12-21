package com.codearena.api.problem;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ProblemSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ProblemSeeder.class);

    // one test case before it is saved: input, expected output, visible to users?
    private record SeedTest(String input, String expectedOutput, boolean sample) {}

    private final ProblemRepository problems;
    private final TestCaseRepository testCases;

    public ProblemSeeder(ProblemRepository problems, TestCaseRepository testCases) {
        this.problems = problems;
        this.testCases = testCases;
    }

    @Override
    @Transactional // problem + its tests are saved together, or not at all
    public void run(String... args) {
        seed(new Problem(
                "sum-of-two",
                "Sum of Two Numbers",
                """
                Read two integers a and b separated by a space.
                Print a + b.

                Constraints: -10^9 <= a, b <= 10^9
                """,
                Difficulty.EASY, 1000, 128),
            List.of(
                new SeedTest("2 3", "5", true),
                new SeedTest("-7 10", "3", true),
                new SeedTest("0 0", "0", false),
                new SeedTest("-5 -6", "-11", false),
                new SeedTest("1000000000 1000000000", "2000000000", false) // largest allowed inputs
            ));

        seed(new Problem(
                "reverse-string",
                "Reverse a String",
                """
                Read one line of text (no spaces).
                Print it reversed.

                Constraints: 1 <= length <= 10^5
                """,
                Difficulty.EASY, 1000, 128),
            List.of(
                new SeedTest("hello", "olleh", true),
                new SeedTest("CodeArena", "anerAedoC", true),
                new SeedTest("a", "a", false),
                new SeedTest("racecar", "racecar", false),
                new SeedTest("12345", "54321", false)
            ));
    }

    private void seed(Problem problem, List<SeedTest> tests) {
        if (problems.existsBySlug(problem.getSlug())) {
            log.info("Problem '{}' already exists, skipping", problem.getSlug());
            return;
        }
        Problem saved = problems.save(problem);
        int ordinal = 1;
        for (SeedTest test : tests) {
            testCases.save(new TestCase(saved, test.input(), test.expectedOutput(), test.sample(), ordinal++));
        }
        log.info("Seeded problem '{}' with {} test cases", saved.getSlug(), tests.size());
    }
}

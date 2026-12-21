package com.codearena.api.problem;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TestCaseRepository extends JpaRepository<TestCase, Long> {

    // all tests (sample + hidden) — used by the judge worker
    List<TestCase> findByProblemIdOrderByOrdinal(Long problemId);

    // sample tests only — safe to show users
    List<TestCase> findByProblemIdAndSampleTrueOrderByOrdinal(Long problemId);
}

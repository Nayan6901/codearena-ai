# CodeArena AI — Product Requirements Document

| Field | Value |
|---|---|
| Product | CodeArena AI — online code judge with AI plagiarism detection and AI hints |
| Owner | Nayan Dhavan |
| Status | Draft v1.0 |
| Repository | https://github.com/Nayan6901/codearena-ai |
| Last updated | 18 Dec 2026 |

---

## 1. Summary

CodeArena AI is a web platform where users solve programming problems in C++, Java or Python. Submitted code is compiled and executed inside isolated Docker containers, judged against hidden test cases, and the verdict is streamed back live. Two AI features sit on top of the judge:

1. **Plagiarism (code-clone) detection** — a trained model flags pairs of submissions that are suspiciously similar even after renaming variables or reordering code.
2. **AI hint engine** — a retrieval-augmented (RAG) assistant gives step-by-step hints grounded in the problem's editorial, without revealing the full solution.

## 2. Problem statement

- Learners get stuck on problems and either give up or copy full solutions, which teaches nothing.
- Instructors and contest organisers cannot manually check hundreds of submissions for copying; simple text diff misses renamed or restructured code.
- Running untrusted code safely is hard: a naive judge can be crashed, used to attack the host, or abused with infinite loops.

## 3. Goals and non-goals

### Goals
| ID | Goal |
|---|---|
| G1 | Judge untrusted C++, Java and Python code safely and correctly. |
| G2 | Scale judging throughput horizontally by adding worker processes. |
| G3 | Detect semantically similar (cloned) submissions with a trained ML model that beats a simple baseline. |
| G4 | Give useful hints that do not leak complete solutions. |
| G5 | Be deployable with one command (Docker Compose) and through CI/CD to AWS. |

### Non-goals (v1)
- Contests, timers, rankings across contests.
- Languages beyond C++, Java and Python.
- Cross-language plagiarism detection (e.g. Java copied into Python).
- Mobile app.
- Payments, public user profiles, discussion forums.

## 4. Users

| Persona | Needs |
|---|---|
| **Learner** | Read a problem, write code in the browser, get a fast and correct verdict, ask for a hint when stuck. |
| **Admin / instructor** | Add problems and test cases, upload editorials, review flagged plagiarism pairs. |

## 5. User stories

| ID | As a… | I want to… | So that… |
|---|---|---|---|
| US-1 | Learner | register and log in | my submissions are saved to my account |
| US-2 | Learner | browse problems by difficulty and tag | I can choose what to practise |
| US-3 | Learner | write code in a browser editor and submit it | I don't need a local setup |
| US-4 | Learner | see my verdict update live (Queued → Running → Accepted / Wrong Answer …) | I don't have to refresh |
| US-5 | Learner | see which test failed for sample tests, and runtime and memory used | I can debug |
| US-6 | Learner | request a hint for my current code | I can make progress without seeing the answer |
| US-7 | Admin | create problems with sample and hidden test cases | the judge has data to test against |
| US-8 | Admin | upload an editorial per problem | the hint engine has grounded material |
| US-9 | Admin | see a ranked list of suspicious submission pairs per problem | I can review likely copying |

## 6. Functional requirements

### 6.1 Accounts and auth
| ID | Requirement | Acceptance criteria |
|---|---|---|
| FR-1 | Register with email and password; passwords hashed with BCrypt. | Duplicate email rejected with HTTP 409. Plain-text password never stored or logged. |
| FR-2 | Login returns a signed JWT (access token, 1 h expiry). | Protected endpoints return 401 without a valid token. |
| FR-3 | Roles: `USER`, `ADMIN`. | Admin endpoints return 403 for `USER`. |

### 6.2 Problems
| ID | Requirement | Acceptance criteria |
|---|---|---|
| FR-4 | List problems with title, difficulty, tags; paginated. | `GET /api/problems?page=0&size=20` returns ≤ 20 items. |
| FR-5 | Problem detail shows statement, constraints, sample tests, time and memory limit. | Hidden tests are never returned to users. |
| FR-6 | Admin can create/update problems and test cases. | Validation: time limit 0.5–10 s, memory limit 64–512 MB. |

### 6.3 Submissions and judging
| ID | Requirement | Acceptance criteria |
|---|---|---|
| FR-7 | Submit code for a problem with language `cpp`, `java` or `python`. | Returns HTTP 202 with `submissionId` in < 200 ms (judging is asynchronous). Source limited to 64 KB. |
| FR-8 | Submission is placed on a Redis Stream job queue. | Job is visible in the stream immediately after the API responds. |
| FR-9 | A worker consumes the job, compiles (if needed) and runs the code against every test case in a fresh sandbox. | Each submission runs in its own container that is removed afterwards. |
| FR-10 | Verdicts: `ACCEPTED`, `WRONG_ANSWER`, `TIME_LIMIT_EXCEEDED`, `MEMORY_LIMIT_EXCEEDED`, `RUNTIME_ERROR`, `COMPILATION_ERROR`, `INTERNAL_ERROR`. | Judging stops at the first failing test. Output comparison ignores trailing whitespace and trailing newlines. |
| FR-11 | Record runtime (ms) and peak memory (KB) of the slowest test. | Shown on the submission result. |
| FR-12 | Live verdict updates over WebSocket. | Client receives `QUEUED`, `RUNNING`, final verdict without polling. A REST `GET /api/submissions/{id}` fallback exists. |
| FR-13 | Rate limit: max 10 submissions per user per minute. | 11th request in a minute returns HTTP 429. |
| FR-14 | Submission history per user. | `GET /api/submissions?mine=true` lists newest first. |

### 6.4 Plagiarism detection (ML)
| ID | Requirement | Acceptance criteria |
|---|---|---|
| FR-15 | Every `ACCEPTED` C/C++ submission is embedded by the AI service and the vector stored in PostgreSQL (pgvector). | Embedding saved within 30 s of the verdict. |
| FR-16 | For a new submission, find the top-k (k = 10) nearest submissions to the same problem by other users, then score each pair with the trained clone classifier. | Pairs above the decision threshold are saved as plagiarism flags with a similarity score. |
| FR-17 | Admin view lists flagged pairs per problem, highest score first, with side-by-side code. | Admin can mark a flag as `CONFIRMED` or `DISMISSED`. |
| FR-18 | The system never auto-penalises users; flags are for human review only. | No verdict or score changes because of a flag. |

### 6.5 AI hint engine (RAG)
| ID | Requirement | Acceptance criteria |
|---|---|---|
| FR-19 | Admin uploads an editorial (Markdown); it is chunked and embedded into pgvector. | Chunks are linked to their problem. |
| FR-20 | Learner requests a hint, optionally with current code and last verdict. The service retrieves the top editorial chunks for that problem and asks the LLM for **one** next-step hint. | Response in < 8 s (p95). |
| FR-21 | Guardrails: the hint must not contain a complete solution. Responses with code blocks longer than 5 lines, or high similarity to the reference solution, are rejected and regenerated once, then replaced with a safe generic hint. | Leak rate measured on the evaluation set (see §11). |
| FR-22 | Hint levels 1–3 (nudge → approach → pseudocode outline). Max 3 hints per problem per user per day. | 4th request returns HTTP 429. |

## 7. Non-functional requirements

### 7.1 Security — sandbox (most important)
Every run uses a fresh container with:

| Control | Setting |
|---|---|
| Network | `--network none` |
| Memory | `--memory <limit> --memory-swap <limit>` (no swap) |
| CPU | `--cpus 1` |
| Processes | `--pids-limit 64` (stops fork bombs) |
| Filesystem | `--read-only` root; writable `--tmpfs /sandbox` with size cap (64 MB) |
| Privileges | `--cap-drop ALL`, `--security-opt no-new-privileges`, non-root user (`65534`) |
| Time | per-test wall-clock timeout; container killed on timeout |
| Output | stdout/stderr capped at 1 MB; excess → `RUNTIME_ERROR` / `WRONG_ANSWER` |
| Cleanup | container removed after every submission, even on worker crash (`--rm` + periodic sweeper) |

Other security requirements: secrets only via environment variables; JWT secret ≥ 256 bits; hidden tests and reference solutions never exposed through any API; LLM prompts never include hidden tests or the reference solution verbatim.

### 7.2 Performance targets (to be measured, not claimed until measured)
| Metric | Target |
|---|---|
| Submit API latency | p95 < 200 ms |
| Queue → verdict (simple Python problem, 10 tests, 1 worker idle) | p50 < 3 s |
| Throughput | scales roughly linearly from 1 → 4 workers |
| Clone-pair scoring | < 100 ms per pair on CPU |

### 7.3 Reliability
- Redis Streams consumer group; a job is acknowledged (`XACK`) only after the verdict is saved.
- Jobs stuck > 60 s are reclaimed (`XAUTOCLAIM`) by another worker; after 3 failed attempts → `INTERNAL_ERROR` and moved to a dead-letter stream.
- Workers are stateless; any number can run.

### 7.4 Observability
- Structured JSON logs with `submissionId` on every line.
- Metrics (Spring Actuator / Micrometer): queue length, judge duration, verdict counts, sandbox failures.

## 8. Architecture

```text
             React + Monaco editor
                    │  REST  +  WebSocket (STOMP)
                    ▼
        ┌──────────────────────────┐
        │  API service (Spring Boot)│  auth · problems · submissions · rate limit
        └────────────┬─────────────┘
          PostgreSQL │ (pgvector)          Redis
          ◄──────────┤                  ┌────────────────────┐
                     └── XADD job ─────►│ Stream: judge-jobs │
                                         └─────────┬──────────┘
                                   XREADGROUP      │
                        ┌──────────────────────────┴───────┐
                        ▼                                  ▼
              Worker 1 (Spring Boot)    …       Worker N (Spring Boot)
                        │  docker run (sandbox per submission)
                        ▼
                Verdict → PostgreSQL → Redis Pub/Sub → API → WebSocket

        AI service (Python · FastAPI)
          ├── /embed      CodeBERT embeddings
          ├── /clone-score trained classifier
          └── /hint       RAG over editorials (pgvector) → LLM → guardrails
```

### Components
| Component | Tech | Responsibility |
|---|---|---|
| `frontend` | React, Vite, Monaco Editor, Tailwind | Problem list, editor, live verdict, hints, admin pages |
| `api` | Java 21, Spring Boot 3, Spring Security, Spring Data JPA, WebSocket | REST API, auth, rate limiting, enqueue jobs, push verdicts |
| `worker` | Java 21, Spring Boot 3 | Consume jobs, run sandboxes, compare outputs, save verdicts |
| `ai-service` | Python 3.11, FastAPI, PyTorch, Hugging Face Transformers, scikit-learn | Embeddings, clone classifier, RAG hints |
| `postgres` | PostgreSQL 16 + pgvector | Relational data and vectors |
| `redis` | Redis 7 | Job stream, pub/sub, rate-limit counters |
| Sandbox images | `gcc:13`, `eclipse-temurin:21-jdk`, `python:3.12-slim` | Language runtimes |

## 9. Data model

| Table | Key columns |
|---|---|
| `users` | id, email (unique), password_hash, role, created_at |
| `problems` | id, slug (unique), title, statement_md, difficulty, tags[], time_limit_ms, memory_limit_mb |
| `test_cases` | id, problem_id, input, expected_output, is_sample, ordinal |
| `submissions` | id, user_id, problem_id, language, source_code, status, verdict, runtime_ms, memory_kb, failed_test_ordinal, created_at, judged_at |
| `code_embeddings` | submission_id (PK), embedding `vector(768)` |
| `plagiarism_flags` | id, submission_a, submission_b, score, model_version, review_status, created_at |
| `editorial_chunks` | id, problem_id, chunk_text, embedding `vector(768)` |
| `hint_requests` | id, user_id, problem_id, level, accepted_by_guardrail, created_at |

## 10. API (v1)

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/register` | – | Create account |
| POST | `/api/auth/login` | – | Get JWT |
| GET | `/api/problems` | – | List problems |
| GET | `/api/problems/{slug}` | – | Problem detail + sample tests |
| POST | `/api/submissions` | USER | Submit `{problemSlug, language, sourceCode}` → 202 `{submissionId}` |
| GET | `/api/submissions/{id}` | owner | Status and verdict |
| GET | `/api/submissions?mine=true` | USER | My history |
| WS | `/ws` → topic `/topic/submissions/{id}` | owner | Live status |
| POST | `/api/problems/{slug}/hint` | USER | `{level, sourceCode?}` → `{hint}` |
| POST | `/api/admin/problems` | ADMIN | Create problem + tests |
| PUT | `/api/admin/problems/{slug}/editorial` | ADMIN | Upload editorial |
| GET | `/api/admin/plagiarism?problem={slug}` | ADMIN | Flagged pairs |
| PATCH | `/api/admin/plagiarism/{id}` | ADMIN | Confirm / dismiss |

Errors use one JSON shape: `{ "error": "CODE", "message": "…" }`.

## 11. AI / ML specification

### 11.1 Code-clone detector
- **Dataset:** POJ-104 (CodeXGLUE clone-detection benchmark): C/C++ programs for 104 problems. Two programs solving the same problem are treated as semantic clones; programs from different problems as non-clones. Use the official train / validation / test split — no problem appears in more than one split.
- **Important caveat:** POJ-104 measures *semantic similarity*, not proven plagiarism. That is why flags go to human review (FR-18). Detector scope in v1 is **C/C++ only** because the dataset is C/C++.
- **Baseline (must build first):** token TF-IDF + cosine similarity, threshold tuned on validation.
- **Model:** `microsoft/codebert-base` embeddings (mean-pooled, 768-d) + AST features (node-type histogram from tree-sitter), pair features = [|a−b|, a·b, cosine, AST distance] → logistic regression or small MLP. Optional: fine-tune CodeBERT with contrastive loss if time allows.
- **Metrics to report:** MAP@R (the CodeXGLUE metric for POJ-104) for retrieval; precision, recall, F1 and confusion matrix for pair classification on the test split; baseline vs model side by side.
- **Threshold:** chosen on validation to favour precision (target ≥ 0.90 precision) because false accusations are costly.
- **Versioning:** model file and `model_version` stored with every flag.

### 11.2 Hint engine (RAG)
- **Retrieval:** editorial chunks (~300 tokens, 50-token overlap) embedded and stored in pgvector; top-4 by cosine similarity, filtered by `problem_id`.
- **Generation:** LLM provider behind an interface (`HintModel`) so it can be swapped (e.g. Gemini or OpenAI). Temperature 0.3.
- **Prompt rules:** give one next step for the requested level; never output complete code; reference the user's code only to point at the bug area.
- **Guardrails:** reject responses with a code block > 5 lines or similarity to the reference solution above a threshold; regenerate once; otherwise return a safe generic hint.
- **Evaluation set:** 30 (problem, buggy code) cases written by hand. Measure: leak rate (target 0%), helpfulness rated 1–5 by the author, p95 latency.

## 12. Tech stack

Java 21 · Spring Boot 3 · Spring Security · Spring Data JPA · PostgreSQL 16 + pgvector · Redis 7 (Streams, Pub/Sub) · Docker · React + Vite + Monaco · Python 3.11 · FastAPI · PyTorch · Hugging Face Transformers · scikit-learn · tree-sitter · GitHub Actions · AWS (EC2 for compute; S3 for model artifacts).

## 13. Repository layout

```text
codearena-ai/
├── api/                 Spring Boot API
├── worker/              Spring Boot judge worker
├── ai-service/          FastAPI: embeddings, clone model, hints
│   └── training/        notebooks + scripts for POJ-104
├── frontend/            React app
├── sandbox/             Dockerfiles for language runtimes
├── docs/                PRD, architecture diagram, evaluation results
├── docker-compose.yml
└── .github/workflows/   CI (build + tests) and CD (deploy)
```

## 14. Milestones

| Phase | Scope | Exit criteria |
|---|---|---|
| **P1 — Judge core** | Problems, submissions, Redis Stream, worker, Docker sandbox, all verdicts, REST status | A Python, a C++ and a Java solution each get the correct verdict; an infinite loop gets TLE; a fork bomb and a network call are blocked. |
| **P2 — Product** | Auth, React editor, live WebSocket verdicts, rate limiting, history, admin problem creation | End-to-end demo in the browser. |
| **P3 — Plagiarism ML** | Baseline, CodeBERT model, evaluation report, AI service `/clone-score`, pgvector search, admin flags page | Model beats baseline on the test split; metrics in `docs/evaluation.md`. |
| **P4 — Hints** | Editorial ingestion, RAG, guardrails, evaluation set | Leak rate and latency measured and reported. |
| **P5 — Ship** | Docker Compose, GitHub Actions CI/CD, AWS deploy, load test, README with diagram and GIF | Public demo link; load-test numbers recorded. |

## 15. Résumé claims → definition of done

Every bullet on the résumé must be backed by working code in the repository before applying.

| Résumé bullet | Proof required |
|---|---|
| Ran C++, Java and Python submissions in Docker sandboxes via a Redis queue and Spring Boot workers | P1 complete; sandbox security tests pass; README shows the queue/worker design |
| Trained a code-clone detector with CodeBERT embeddings and AST features on the POJ-104 dataset | P3 complete; `docs/evaluation.md` with baseline vs model metrics |
| Built a RAG hint engine (pgvector + LLM) that guides users without revealing full solutions | P4 complete; evaluation set and leak-rate result committed |

Metrics to add to the résumé once measured: model F1 / MAP@R, judge latency (p50), throughput with N workers.

## 16. Risks and mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Sandbox escape or host abuse | Critical | All controls in §7.1; never run the worker as root on a shared host; no Docker socket exposed to the API service. |
| Docker-in-Docker complexity on deployment | High | Workers run on an EC2 host with Docker installed and talk to the local daemon; API and workers deploy separately. |
| CodeBERT training too slow on a laptop | Medium | Use pre-trained embeddings + classifier first (CPU friendly); train or fine-tune on Google Colab GPU. |
| LLM leaks solutions | Medium | Guardrails + evaluation set + hint levels. |
| LLM API cost / quota | Low–Medium | Daily hint limits; cache hints per (problem, level, verdict). |
| Scope too large for the time available | High | Ship phases in order; never list an unfinished phase on the résumé as complete. |

## 17. Development prerequisites (this PC, checked 18 Dec 2026)

| Tool | Status | Action |
|---|---|---|
| JDK 21 | Installed at `C:\Program Files\Java\jdk-21` | `java` on PATH currently points to **Java 8** — set `JAVA_HOME` to JDK 21 and put `%JAVA_HOME%\bin` first in PATH. |
| Maven 3.9.11 | Installed | — |
| Node.js 22 | Installed | — |
| Git 2.50 | Installed | — |
| Docker | **Not installed** | Install Docker Desktop with the WSL 2 backend — required for the sandbox, Postgres and Redis. |
| Python 3.11 | Only the Microsoft Store alias was found | Install Python 3.11 from python.org for the AI service. |

## 18. Open questions

1. Which LLM provider for hints (Gemini vs OpenAI)? Depends on available free credits.
2. Should Java and Python submissions also be embedded for plagiarism later (needs a different dataset, e.g. BigCloneBench for Java)?
3. Seed problem set: write 10–15 original problems, or import from a permissively licensed source?

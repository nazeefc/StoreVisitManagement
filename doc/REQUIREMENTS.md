# Project Requirements and Traceability

## Scope and provenance

This is a retrospective requirements record for initial setup through Day 19, reconstructed from the [development plan](DEVELOPMENT_PLAN.md), [README](../README.md), developer observations, and source references. The supplied Day 16 and Day 17 trainer outcomes are identified below. Original slides for every day are not archived here; other criteria are reconstructed implementation requirements, not verbatim trainer quotations.

The objective is employee-scoped store work, offline tasks and photographic evidence, and recovery-capable synchronization with a separate laptop mock server. This bootcamp deliverable does not establish production readiness. Instrumentation and Room migration test execution are outside the approved Day 19 checklist; no execution or passing result is claimed.

## Functional requirements and acceptance traceability

| ID / milestone / provenance | Requirement and acceptance criterion | Implementation reference | Evidence and actual status |
|---|---|---|---|
| FR-01 Setup / reconstructed | Build an Android application with a separately runnable mock service. | [Gradle](../app/build.gradle.kts), [server setup](../mock-server/README.md) | Initial commits 85796d0, 1a1b8f2, 6881d94; historical builds successful. |
| FR-02 Day 15 / reconstructed | Authenticate employee; reject invalid credentials; revoke session on logout. | [AuthRepository](../app/src/main/java/com/example/storevisitmanagement/data/repository/AuthRepository.kt), [server](../mock-server/server.js) | [TR-01/02 and API suite](TEST_REPORT.md); historical observations/API results. |
| FR-03 Day 15 / reconstructed | Display and search only assigned stores with loading/error handling. | [StoreRepository](../app/src/main/java/com/example/storevisitmanagement/data/repository/StoreRepository.kt) | [TR-03](TEST_REPORT.md); manual dashboard/search observations. |
| FR-04 Day 16 / trainer | Create, edit, filter and complete tasks; validate blank titles. | [TaskViewModel](../app/src/main/java/com/example/storevisitmanagement/ui/tasks/TaskViewModel.kt) | [Day 16 observations](DEVELOPMENT_PLAN.md); manually demonstrated. |
| FR-05 Day 16 / trainer | Associate each task with the selected store. | [TaskEntity](../app/src/main/java/com/example/storevisitmanagement/data/local/entity/TaskEntity.kt), [TaskRepository](../app/src/main/java/com/example/storevisitmanagement/data/repository/TaskRepository.kt) | Source relationships and manual selected-store workflow. |
| FR-06 Day 16 / trainer | Capture and compress photos; keep references linked to parent tasks. | [ImageUtils](../app/src/main/java/com/example/storevisitmanagement/util/ImageUtils.kt), [PhotoEntity](../app/src/main/java/com/example/storevisitmanagement/data/local/entity/PhotoEntity.kt) | [TR-05/06](TEST_REPORT.md); capture, thumbnails and preview observed. |
| FR-07 Day 16 / trainer | Room retains tasks after restart; local photos remain accessible offline. | [AppDatabase](../app/src/main/java/com/example/storevisitmanagement/data/local/AppDatabase.kt) | [TR-07/09](TEST_REPORT.md); developer-confirmed persistence. |
| FR-08 Day 17 / trainer | Pending offline work remains visible after restart and uploads when constraints permit after reconnecting. | [SyncManager](../app/src/main/java/com/example/storevisitmanagement/data/sync/SyncManager.kt), [SyncWorker](../app/src/main/java/com/example/storevisitmanagement/data/sync/SyncWorker.kt) | [TR-08/09 and recovery](TEST_REPORT.md); recovery observed, immediate execution not guaranteed. |
| FR-09 Day 17 / trainer | Retry failed transient requests without duplicate server rows. | [SyncRetryPolicy](../app/src/main/java/com/example/storevisitmanagement/data/sync/SyncRetryPolicy.kt), [server](../mock-server/server.js) | API idempotency scenarios and sampled UUID only; no whole-dataset duplicate audit. |
| FR-10 Day 17 / reconstructed | Preserve identity on edits, reject stale/conflicting timestamps, acknowledge matching revisions, and propagate deletion tombstones. | [review corrections](CODEX_REVIEW.md), [server](../mock-server/server.js) | 26-test historical API result; separate Worker lost-ack test not performed. |
| FR-11 Day 18 / reconstructed | On sync 401 clear matching session, redirect to login, retain Room data, and resume after re-login. | [SessionManager](../app/src/main/java/com/example/storevisitmanagement/data/SessionManager.kt), [MainActivity](../app/src/main/java/com/example/storevisitmanagement/MainActivity.kt) | [session recovery](screenshots/day19/10_session_expiry_recovery.png); manually verified. |
| FR-12 Day 19 / recorded workload | Retain and sync 100 offline tasks and 50 photos for STR-003. | [test report](TEST_REPORT.md) | PASS recorded; server totals 119/58 include earlier records. |
| FR-13 Day 19 / submission | Provide working APK, diagrams, evidence and Git history. | [submission checklist](CURRENT_STATUS.md), [architecture](ARCHITECTURE.md) | Debug historically installed; unsigned Release; current documentation submission pending. |

## Non-functional requirements

| ID | Criterion | Evidence / limitation |
|---|---|---|
| NFR-01 Data protection | Preserve existing Room data and employee/store scoping. | Entity/DAO/repository design; manual persistence evidence does not prove every adversarial case. |
| NFR-02 Responsiveness (Day 16 trainer) | Capture/compression must leave UI usable. | Manual offline capture had no observed hang; no universal performance guarantee. |
| NFR-03 Invalid input (Day 16 trainer) | Reject invalid task input and show recoverable errors. | Blank-title observation and existing JVM validation tests. |
| NFR-04 Privacy | Keep tokens encrypted and photos private; exclude secrets/generated data from Git. | [AGENTS](../AGENTS.md), SessionManager and FileProvider implementation. |
| NFR-05 Recovery | Constraint-based, employee-specific background work with bounded unexpected-error handling. | [architecture](ARCHITECTURE.md); in-flight interruption, prolonged-backoff and FAILED-state demonstrations remain unverified. |
| NFR-06 Governance | Approval, scoped implementation, independent Codex review and developer-controlled submission. | [16-step workflow](../AGENTS.md); Cursor substitution acceptance unconfirmed. |
| NFR-07 Evidence quality | Distinguish observation, automation and historical evidence. | 10 JVM tests (3 retry policy, 1 example, 6 validation), 26 API tests, 16 Day 19 screenshots; no tests rerun for these documents. |

## Daily acceptance and delivery

Initial setup establishes build/network foundations. Day 15 establishes login/stores. Day 16 supplies the eight functional/acceptance outcomes above and APK, database diagram, persistence evidence and Git commits. Day 17 adds offline pending work, reconnect upload and duplicate-safe retry. Day 18 retains historical **PARTIAL** monitoring status. Day 19 records **PASS (Recovery)** after connectivity/session restoration; actual in-flight interruption remains unverified.

Connectivity recovery (restoring server reachability) and session recovery (successful re-login after 401) are separate observations. Manual HTTP 500 then 200 WorkManager recovery is distinct from automated API Test 22. See [debug evidence](DEBUG_LOG.md), [review history](CODEX_REVIEW.md), and [decisions](DECISIONS_LOG.md).

The complete repository/demonstration checklist and remaining handoff items are maintained in [CURRENT_STATUS](CURRENT_STATUS.md).

# StoreVisitManagement — AI Agent Instructions & Governance

## 1. Project Context

- **Project**: StoreVisitManagement, an Android field-store visit application for the Android Developer Bootcamp Week 4 milestone.
- **Purpose**: Support assigned-store access, offline task work, photo evidence, and synchronization through a separate mock REST server.
- **Status as of November 30, 2026**: Work through Day 19 is represented in source and historical documentation. Recorded results include Debug and Release APK builds, 10 JVM unit tests, 26 mock-server API tests, device observations, and 16 Day 19 screenshots. Some verification remains incomplete: actual in-flight interruption, prolonged-backoff recovery, and FAILED-state monitoring are not verified. The Release APK is unsigned. The corrected instructions and development plan were committed in d770195. The current documentation corrections remain pending Git submission.
- “Verified” means supported by a recorded test result or developer observation; it does not imply production readiness.

## 2. Actual Build and Dependency Configuration

Values below were checked against the project version catalog and Gradle files.

| Setting | Configured value |
|---|---|
| Android Gradle Plugin | 9.5.2 |
| Kotlin | AGP 9 built-in Kotlin; no separate Kotlin Gradle plugin version declared |
| KSP | 2.3.14 |
| Gradle wrapper | 9.6.0 |
| Java source and target compatibility | 17 |
| compileSdk / targetSdk / minSdk | 37 / 37 / 26 |
| Room runtime, KTX, and compiler | 2.8.5 |
| Retrofit and Gson converter | 2.11.0 |
| OkHttp and logging interceptor | 4.12.0 |
| Gson | 2.11.0 |
| WorkManager KTX | 2.9.1 |
| Security Crypto | 1.1.0 |
| Lifecycle | 2.8.7 |
| Navigation | 2.8.5 |
| Coroutines | 1.9.0 |
| ExifInterface | 1.4.2 |
| AndroidX core KTX | 1.10.1 |
| AppCompat | 1.8.0 |
| Material Components | 1.14.0 |
| Activity KTX | 1.13.0 |
| ConstraintLayout | 2.2.2 |
| JUnit | 4.13.2 |
| AndroidX Test JUnit / Espresso | 1.3.0 / 3.7.0 |

Configuration references: [version catalog](gradle/libs.versions.toml), [app Gradle configuration](app/build.gradle.kts), [root Gradle configuration](build.gradle.kts), and [Gradle wrapper properties](gradle/wrapper/gradle-wrapper.properties).

## 3. Architecture and Source Map

- **UI and navigation**: XML layouts with ViewBinding, Activities and Fragments, Navigation Component, and lifecycle-aware Flow collection.
- **ViewModels**: AuthViewModel, StoreListViewModel, and TaskViewModel.
- **Repositories**: AuthRepository, StoreRepository, and TaskRepository.
- **Local database**: Room AppDatabase with StoreEntity, TaskEntity, and PhotoEntity; version 1-to-2 migration is MIGRATION_1_2.
- **Android network client**: ApiClient owns Retrofit and OkHttp. AuthApiService, StoreApiService, and SyncApiService define the client APIs.
- **Background work**: SyncManager schedules SyncWorker using a CONNECTED constraint and employee-scoped unique work named StoreVisitSyncWork_{employeeId}. The configured policy is APPEND_OR_REPLACE. WorkManager is constraint-based deferred work; it does not promise immediate execution at a particular time.
- **Laptop server**: A separate Node.js/Express process with SQLite and a persistent uploads directory. It does not contain the Android Retrofit client.
- **Session**: SessionManager stores the opaque server-issued bearer token, employee profile, and expiry in Keystore-backed EncryptedSharedPreferences using AES256_SIV key encryption and AES256_GCM value encryption. It exposes session validity as StateFlow.
- **Photo storage**: Compressed photo files are stored under app-private filesDir/photos; Room stores their references.

Key source: [MainActivity](app/src/main/java/com/example/storevisitmanagement/MainActivity.kt), [SessionManager](app/src/main/java/com/example/storevisitmanagement/data/SessionManager.kt), [ApiClient](app/src/main/java/com/example/storevisitmanagement/data/remote/ApiClient.kt), [AppDatabase](app/src/main/java/com/example/storevisitmanagement/data/local/AppDatabase.kt), [SyncManager](app/src/main/java/com/example/storevisitmanagement/data/sync/SyncManager.kt), and [SyncWorker](app/src/main/java/com/example/storevisitmanagement/data/sync/SyncWorker.kt).

## 4. Roles

- **Gemini agent**: May help analyze, plan, implement approved changes, run relevant verification, and update approved documentation.
- **Codex**: Provides independent review of plans, code, security, data integrity, and documentation when requested or required by the approved workflow.
- **Developer**: Decides scope and approval, reviews changes, ensures understanding of important implementation details, and controls Git submission and release handoff.

### Actual tooling workflow

Gemini is used through Android Studio's built-in agent for approved planning and implementation. Codex provides independent review and may apply explicitly approved corrections. The developer approves scope, understands changes, and controls submission. Cursor is not used; no Cursor configuration is required by this repository workflow. Trainer acceptance of this tool substitution has not been independently confirmed.

## 5. Mandatory AI Development Workflow

For implementation work, follow these steps in order and keep the process proportional to the requested task:

1. Explore the repository, Git state/history, and relevant documentation read-only before proposing changes.
2. Analyze user and trainer requirements, constraints, and existing behavior.
3. Prepare an implementation plan.
4. Define concrete acceptance criteria.
5. Prepare architecture or flow diagrams when they clarify the change.
6. Identify relevant risks, edge cases, and data-loss concerns.
7. Prepare a scope-appropriate verification plan.
8. Obtain explicit developer approval before implementing changes.
9. Modify only the approved files and scope.
10. Explain the resulting implementation so the developer can understand and explain its important behavior.
11. Inspect every relevant staged, unstaged, and untracked diff.
12. Run only verification relevant to the approved change; report what was and was not run.
13. Obtain an independent Codex review for every AI-assisted implementation before treating the implementation as complete or ready for submission.
14. Correct approved review findings and inspect the resulting diff.
15. Update documentation and evidence accurately, distinguishing historical results from newly run checks.
16. Leave staging, commits, pushes, merges, and release handoff under developer control unless explicitly authorized.

Read-only reviews do not require code changes. Documentation-only changes do not require APK builds or application tests unless the developer specifically requests them. Do not repeat tests merely because they appear in this workflow; base verification on scope and approval.

## 6. Coding and Architecture Practices

- Follow the established MVVM and repository structure rather than adding a new architecture without need.
- Collect UI state using lifecycle-aware APIs such as repeatOnLifecycle at STARTED.
- Preserve existing naming, null-safety, coroutine, Room, and navigation patterns.
- Treat statements about performance, memory, security, and reliability as claims requiring evidence; avoid absolutes such as “zero leaks” or “guaranteed execution.”

## 7. Offline and Synchronization Rules

- Room is the local source of truth. Local task/photo changes are persisted with PENDING state.
- Keep client UUIDs stable across retries.
- Schedule employee-scoped unique WorkManager work with a CONNECTED constraint; scheduling does not guarantee immediate execution.
- Preserve the implemented four-stage operation order:
  1. Pending photo deletions.
  2. Task deletion tombstones.
  3. Ordinary task synchronization.
  4. Photo uploads whose parent tasks are synced.
- Retry I/O failures and HTTP 408, 429, and 5xx responses with the configured exponential backoff. Permanent validation failures must not be described as retryable. Unexpected failures use bounded handling.
- On HTTP 401, clear only the matching captured employee/token session and preserve Room records. MainActivity observes session validity and redirects to login; successful re-login schedules eligible synchronization.
- Server task updates use UUID conflict handling and updatedAt checks. Acknowledgements must not mark a newer local revision as synced.
- Deletions use tombstones; the server transactionally tombstones child photo rows when accepting a task tombstone. Physical server image cleanup remains deferred.

## 8. Security, Privacy, and Data Protection

- Never expose passwords, credentials, authentication tokens, or private employee information in logs, screenshots, or documentation.
- Do not hardcode credentials or treat the local mock service as a production authentication system.
- Preserve employee and assigned-store scoping in database and server operations.
- Keep captured images in app-private storage and validate canonical paths before file operations.
- Do not run database reset, deletion, destructive migration, or other destructive data operation without explicit authorization. Preserve existing user data.
- Do not submit or commit secrets, credentials, authentication tokens, SQLite database files or sidecars (including WAL/SHM), server uploads, build outputs/APKs, IDE-generated .idea files, node_modules, temporary files, private device identifiers, or personal filesystem paths. Check ignore rules and the exact Git file list before submission.

## 9. Verification and Evidence

- Relevant existing JVM tests are TaskValidationTest, SyncRetryPolicyTest, and ExampleUnitTest.
- The mock-server assertion suite is mock-server/test-api.js.
- Use device/emulator verification only when needed and approved for the task.
- Keep evidence genuine, link it with repository-relative paths, and distinguish manual device observations from automated API/JVM tests.
- Do not claim unexecuted migration/instrumentation tests or infer complete duplicate prevention from one sampled UUID.

## 10. Git and Documentation Governance

- Work on the branch designated for the current task; do not hardcode one feature branch as the only permitted branch.
- Change only approved files. Never stage, commit, push, merge, or switch branches unless explicitly authorized.
- Preserve useful historical Day 15–18 documentation while clearly distinguishing later evidence from contemporaneous observations.
- Follow repository instructions such as [README](README.md), [architecture documentation](doc/ARCHITECTURE.md), [test report](doc/TEST_REPORT.md), [debug log](doc/DEBUG_LOG.md), and [current status](doc/CURRENT_STATUS.md).
- Report uncertainty directly rather than filling gaps with invented history, test results, metrics, dates, or review outcomes.

Related documents: [requirements](doc/REQUIREMENTS.md), [decisions](doc/DECISIONS_LOG.md), [review history](doc/CODEX_REVIEW.md), and [development plan](doc/DEVELOPMENT_PLAN.md).

# StoreVisitManagement — Retrospective Development Plan

> **Retrospective, not an original project plan.** This account was reconstructed from the repository’s Git history, current source/configuration, existing project documents, screenshots, test records, and developer-confirmed observations available on November 30, 2026. It distinguishes the trainer milestone scope from implementation choices and later observations. Where no contemporaneous record is available, the gap is stated instead of inferred.

## 1. Project Summary and Evidence Limits

The project is an Android application for employee login, assigned stores, offline task management, photo evidence, and later synchronization through a standalone laptop mock server. The trainer’s Week 4 milestones cover Days 15–19. The plan below records what is implemented and what evidence supports it; it does not claim production readiness.

**Current recorded limitations:** Day 18 remains historically PARTIAL. Day 19 recovery after connectivity/session restoration is PASS (Recovery), but interruption of an actually in-flight request remains unverified. Automatic recovery after prolonged WorkManager backoff and a FAILED-state monitoring demonstration remain unverified. The Release APK is unsigned.

## 2. Project Setup and Milestone 1 Foundation

### Consolidated development timeline

This table summarizes the documented project journey. Commit identifiers refer to the historical Git records listed later in this document.

| Day | Objectives | Implementation | Testing | Status | Git Commit |
|---|---|---|---|---|---|
| Initial setup | Create the Android project and establish its build foundation. | Initial project, dependency configuration, standalone mock server, and ADB reverse setup. | No consolidated test count is documented for initial setup. | Foundation recorded in Git history. | `85796d0`, `1a1b8f2`, `6881d94`, `91877b8` |
| Day 15 | Login, assigned stores, and search. | Opaque bearer sessions, REST login/stores, dashboard, and search. | Historical manual use is recorded; no exact Day 15 count. | Implemented; later screenshots are retrospective illustrations. | `e76ebf2` |
| Day 16 | Offline tasks, store association, camera, and Room persistence. | Task CRUD/filtering, photos, private file storage, and Room relationships. | Developer-confirmed device observations; no new tests claimed here. | Core features manually demonstrated. | `673b1b3` |
| Day 17 | Offline synchronization, retry, and recovery. | WorkManager task/photo sync, stable UUIDs, revision checks, and tombstones. | Reported 10 JVM tests and 26 API tests in final project results; manual recovery observations documented. | Implemented; actual in-flight interruption remains unverified. | `21df810` |
| Day 18 | Session expiry handling and debugging/monitoring. | StateFlow session observation, login redirect, and re-login sync recovery. | HTTP 401 redirect and re-login recovery manually observed; in-flight interruption not confirmed. | **PARTIAL** historically. | `b5f0aac` |
| Day 19 | Stress verification, builds, evidence, and release preparation. | 100 offline tasks and 50 photos for STR-003; Debug/Release builds and evidence documentation. | 10 JVM tests, 26 API tests, builds, and developer observations as detailed below. | **PASS (Recovery)** for connectivity/session recovery; in-flight interruption unverified. | `49ce2c9` |

### Historical setup sequence

| Commit | Recorded change |
|---|---|
| 85796d0 | Initial Android project |
| 1a1b8f2 | Milestone 1 dependency configuration |
| 6881d94 | Standalone mock REST server |
| e76ebf2 | Login and assigned-stores dashboard |
| 91877b8 | ADB reverse connection documentation |

Relevant files include [settings.gradle.kts](../settings.gradle.kts), [root build configuration](../build.gradle.kts), [version catalog](../gradle/libs.versions.toml), [app build configuration](../app/build.gradle.kts), [mock server README](../mock-server/README.md), [server implementation](../mock-server/server.js), [login fragment](../app/src/main/java/com/example/storevisitmanagement/ui/auth/LoginFragment.kt), [authentication repository](../app/src/main/java/com/example/storevisitmanagement/data/repository/AuthRepository.kt), [store list fragment](../app/src/main/java/com/example/storevisitmanagement/ui/stores/StoreListFragment.kt), and [store repository](../app/src/main/java/com/example/storevisitmanagement/data/repository/StoreRepository.kt).

### Original scope, implementation, and limits

- **Objectives / documented requirements:** Configure an Android application, connect it to an independently run mock server, authenticate an employee, retrieve that employee’s assigned stores, and support store search.
- **Implementation strategy:** Kotlin, XML/ViewBinding, MVVM, repository boundaries, Retrofit/OkHttp in the Android app, and a separate Node.js/Express process with persistent SQLite.
- **Acceptance criteria:** Successful login reaches the assigned-store experience; invalid credentials produce an error; store results are scoped to the authenticated employee; search filters the displayed stores.
- **Technical decisions:** Login token is an opaque bearer session value returned by the server. The server stores and validates it through its sessions table; it is not a JWT.
- **Risks / challenges:** The device and server must use a reachable development URL. A physical Android device can use ADB reverse to reach the host’s loopback port. The mock server is local development infrastructure, not a production backend.
- **Testing / bugs / reviews:** Existing historical project records describe manual login/store verification. A separate exact test count or Day 15 independent-review finding is not available in the reviewed records.
- **Status:** The commits establish these implementation steps. Later Day 19 screenshots illustrate the screens but are not contemporaneous Day 15 evidence.

## 3. Day 15 — Login and Assigned Stores

- **Objectives and documented requirements:** Employee authentication, assigned-store dashboard, and store search.
- **Implementation strategy:** Implement login and store APIs, maintain session state, fetch/cache assigned stores, and render searchable results.
- **Relevant source:** [LoginFragment](../app/src/main/java/com/example/storevisitmanagement/ui/auth/LoginFragment.kt), [AuthViewModel](../app/src/main/java/com/example/storevisitmanagement/ui/auth/AuthViewModel.kt), [AuthRepository](../app/src/main/java/com/example/storevisitmanagement/data/repository/AuthRepository.kt), [AuthApiService](../app/src/main/java/com/example/storevisitmanagement/data/remote/api/AuthApiService.kt), [SessionManager](../app/src/main/java/com/example/storevisitmanagement/data/SessionManager.kt), [StoreListFragment](../app/src/main/java/com/example/storevisitmanagement/ui/stores/StoreListFragment.kt), [StoreListViewModel](../app/src/main/java/com/example/storevisitmanagement/ui/stores/StoreListViewModel.kt), [StoreListAdapter](../app/src/main/java/com/example/storevisitmanagement/ui/stores/StoreListAdapter.kt), and [StoreApiService](../app/src/main/java/com/example/storevisitmanagement/data/remote/api/StoreApiService.kt).
- **Acceptance criteria:** Valid login loads stores for the authenticated employee; invalid login reports failure; search filters stores without changing their ownership.
- **Technical decisions:** The server issues an opaque random bearer token and records session expiry/revocation in SQLite. Retrofit and OkHttp execute in the Android client.
- **Risks and challenges:** Localhost routing differs between emulator and physical device; cached stores must retain the server’s store IDs and employee assignment.
- **Testing performed:** Historical documentation records manual login, dashboard, and search use. The available Day 19 screenshot set includes login and dashboard views; these are retrospective illustrations, not original Day 15 captures.
- **Bugs, root causes, fixes, and independent review:** No distinct Day 15 bug or Codex finding is identified in the available records. Details beyond the documented login/store flow are unavailable.
- **Completion status:** Implemented and reported working in the project history. No separate Day 15 test count is documented.
- **Retrospective evidence:** [Login screen](screenshots/day19/04_login.jpeg) and [Dashboard](screenshots/day19/03_dashboard.jpeg), both captured during Day 19.

## 4. Day 16 — Offline Tasks, Camera, and Room

- **Objectives and trainer requirements:** Create, edit, filter, and complete tasks; associate them with selected stores; capture and compress photos; link photos to tasks; retain tasks and photos offline; handle invalid input; keep capture usable.
- **Implementation strategy:** Persist store/task/photo records with Room, associate tasks through store IDs and photos through task IDs, save images in app-private storage, and expose task/photo state in the store task UI.
- **Relevant source:** [AppDatabase](../app/src/main/java/com/example/storevisitmanagement/data/local/AppDatabase.kt), [StoreEntity](../app/src/main/java/com/example/storevisitmanagement/data/local/entity/StoreEntity.kt), [TaskEntity](../app/src/main/java/com/example/storevisitmanagement/data/local/entity/TaskEntity.kt), [PhotoEntity](../app/src/main/java/com/example/storevisitmanagement/data/local/entity/PhotoEntity.kt), [StoreDao](../app/src/main/java/com/example/storevisitmanagement/data/local/dao/StoreDao.kt), [TaskDao](../app/src/main/java/com/example/storevisitmanagement/data/local/dao/TaskDao.kt), [PhotoDao](../app/src/main/java/com/example/storevisitmanagement/data/local/dao/PhotoDao.kt), [TaskRepository](../app/src/main/java/com/example/storevisitmanagement/data/repository/TaskRepository.kt), [TaskViewModel](../app/src/main/java/com/example/storevisitmanagement/ui/tasks/TaskViewModel.kt), [TaskListFragment](../app/src/main/java/com/example/storevisitmanagement/ui/tasks/TaskListFragment.kt), [TaskListAdapter](../app/src/main/java/com/example/storevisitmanagement/ui/tasks/TaskListAdapter.kt), [PhotoAdapter](../app/src/main/java/com/example/storevisitmanagement/ui/tasks/PhotoAdapter.kt), [ImageUtils](../app/src/main/java/com/example/storevisitmanagement/util/ImageUtils.kt), [FileProvider paths](../app/src/main/res/xml/file_paths.xml), and [manifest](../app/src/main/AndroidManifest.xml).
- **Acceptance criteria:** Task changes persist in Room; task rows belong to the selected store and employee; captured photo references point to files accessible offline; inputs such as an empty title are rejected.
- **Technical decisions:** Room is local persistence for this milestone. Day 16 task and photo CRUD is not evidence of server-side synchronization; background sync was added in Day 17.
- **Risks and challenges:** Camera activity recreation, large image decoding/compression, thumbnail lifecycle, and consistency between photo rows and private files.
- **Bugs and fixes:** Thumbnail collection initially lacked the Fragment’s lifecycle owner. The adapter was changed to receive the Fragment’s viewLifecycleOwner and collect lifecycle-aware.
- **Testing performed:** Developer-confirmed device observations include task create/edit/complete/filter, camera capture, multiple attached photos, thumbnails/preview, photo deletion, offline access, and persistence after closing/reopening. The Stage A/B report recorded a successful Android build and six unit tests; final Day 19 JVM suite later recorded ten tests. Treat screenshots made on Day 19 as later illustrations.
- **Independent review:** The project’s earlier safety reviews raised task/photo deletion, ownership, file cleanup, and lifecycle concerns. The available current documents do not supply one complete, per-finding Day 16 Codex disposition; do not infer that every historic finding was tested.
- **Completion status:** Core Day 16 features were manually demonstrated. The available evidence records manual offline persistence observations; this retrospective does not claim additional test execution.
- **Retrospective evidence:** [Photo preview](screenshots/day19/01_photo_preview.jpeg), [task list](screenshots/day19/02_synced_tasks.jpeg), [offline photos](screenshots/day19/05_offline_photos.png), and [offline tasks](screenshots/day19/06_offline_tasks.png).

## 5. Day 17 — Offline Synchronization and Recovery

- **Objectives and scope:** Persist pending work offline, schedule constraint-based upload after connectivity returns, retry transient failures, avoid duplicate server rows, preserve data through re-login, and synchronize tasks before photo uploads.
- **Implementation strategy:** Add sync metadata through Room migration, schedule employee-scoped unique WorkManager work, send task changes/tombstones before eligible photo uploads, and use stable UUIDs and server conflict checks.
- **Relevant source:** [MIGRATION_1_2 and AppDatabase](../app/src/main/java/com/example/storevisitmanagement/data/local/AppDatabase.kt), [TaskEntity](../app/src/main/java/com/example/storevisitmanagement/data/local/entity/TaskEntity.kt), [PhotoEntity](../app/src/main/java/com/example/storevisitmanagement/data/local/entity/PhotoEntity.kt), [SyncManager](../app/src/main/java/com/example/storevisitmanagement/data/sync/SyncManager.kt), [SyncWorker](../app/src/main/java/com/example/storevisitmanagement/data/sync/SyncWorker.kt), [SyncRetryPolicy](../app/src/main/java/com/example/storevisitmanagement/data/sync/SyncRetryPolicy.kt), [SyncApiService](../app/src/main/java/com/example/storevisitmanagement/data/remote/api/SyncApiService.kt), [server implementation](../mock-server/server.js), [API tests](../mock-server/test-api.js), and [test report](TEST_REPORT.md).
- **Acceptance criteria:** Pending rows survive process restart; WorkManager waits for CONNECTED; tasks/tombstones precede photo uploads; retryable failures can be retried; identical UUID operations do not produce another row; 401 preserves local Room data.
- **Technical decisions:** Four stages execute in this order: pending photo deletions; task deletion tombstones; ordinary task synchronization; photo uploads for tasks acknowledged as synced. WorkManager uses employee-specific unique work, APPEND_OR_REPLACE, CONNECTED constraints, and exponential backoff. It is deferred background execution, not an immediate-time guarantee.
- **Risks and challenges:** Data migration defaults must match Room entity defaults; a retry may follow a server commit whose response was lost; edits may race an acknowledgement; and account/session changes must not cross employee boundaries.
- **Independent Codex findings and implemented corrections:**
  1. TaskEntity/PhotoEntity SQL text defaults did not match MIGRATION_1_2. Defaults were aligned and a migration regression test was added.
  2. Accepting a task tombstone must also tombstone the server’s child photos. The server performs this atomically while preserving employee scoping and UUID idempotency.
  3. Equal updatedAt values must not permit conflicting payloads to overwrite server state. Newer timestamps are accepted; stale updates and conflicting equal-timestamp payloads are rejected; identical retries are acknowledged without a duplicate.
  4. Worker handling must distinguish transient from permanent errors. Transient errors retry with existing exponential backoff; permanent errors do not retry indefinitely; unexpected recoverable errors do not silently become success and receive bounded handling.
- **Corrections and verification:** The reported final JVM result is 10 passed (SyncRetryPolicyTest 3, ExampleUnitTest 1, TaskValidationTest 6); mock-server API result is 26 passed. A separate Worker-level lost-acknowledgement test was not performed.
- **Completion status:** Synchronization implementation and listed JVM/API results are recorded. Do not interpret those results as proving exhaustive duplicate prevention across the entire Day 19 stress data.
- **Relevant documentation and retrospective evidence:** The Day 17 manual observations and correction history are summarized in the [README](../README.md); test counts are in the [test report](TEST_REPORT.md). Later Day 19 screenshots illustrate synchronization/retry/database/API outcomes: [stress sync](screenshots/day19/07_stress_sync_success.png), [WorkManager retry](screenshots/day19/08_workmanager_retry.png), [database state](screenshots/day19/09_database_sync_verified.png), and [API test output](screenshots/day19/14_api_test_results.png). They are not Day 17 captures.

### Room ER diagram

This reflects the current Room entities: stores own task associations through TaskEntity.storeId; tasks own photos through PhotoEntity.taskId. Photo ownership is inherited through the parent task rather than a separate photo employee column.

~~~mermaid
erDiagram
    STORES ||--o{ TASKS : contains
    TASKS ||--o{ PHOTOS : has_evidence

    STORES {
        TEXT id PK
        TEXT name
        TEXT code
        TEXT address
        REAL latitude
        REAL longitude
        TEXT assignedEmployeeId
    }

    TASKS {
        TEXT id PK
        TEXT storeId FK "ON DELETE CASCADE"
        TEXT employeeId
        TEXT title
        TEXT description
        TEXT category
        BOOLEAN isCompleted
        INTEGER createdAt
        INTEGER updatedAt
        TEXT syncStatus
        BOOLEAN isDeleted
        INTEGER lastSyncedAt
    }

    PHOTOS {
        TEXT id PK
        TEXT taskId FK "ON DELETE CASCADE"
        TEXT localFilePath
        INTEGER createdAt
        TEXT syncStatus
        BOOLEAN isDeleted
        INTEGER lastSyncedAt
    }
~~~

### Android and laptop architecture

Retrofit/OkHttp belong to the Android APK. The laptop runs the independent server only.

~~~mermaid
flowchart LR
  subgraph Android["Android application"]
    UI["Fragments and XML"] --> VM["ViewModels"]
    VM --> Repo["Repositories"]
    Repo --> Room[("Room")]
    Repo --> Files["App-private photo files"]
    Repo --> Session["EncryptedSharedPreferences"]
    Repo --> Client["ApiClient: Retrofit and OkHttp"]
    Manager["SyncManager"] --> WM["WorkManager SyncWorker"]
    WM --> Room
    WM --> Client
  end
  subgraph Laptop["Separate laptop process"]
    Server["Node.js and Express"]
    Server --> SQLite[("Persistent SQLite")]
    Server --> Uploads["Uploaded-photo directory"]
  end
  Client -->|"HTTP via 127.0.0.1 and ADB reverse"| Server
~~~

### Offline creation and sync flow

~~~mermaid
flowchart TD
  A["Create or edit task / capture photo"] --> B["Commit task/photo reference to Room; photo bytes in private files"]
  B --> C["Pending state remains visible offline"]
  C --> D["SyncManager enqueues employee-specific unique work"]
  D --> E{"CONNECTED constraint met?"}
  E -->|No| E
  E -->|Yes| F["Photo deletions"]
  F --> G["Task tombstones"]
  G --> H["Ordinary task sync"]
  H --> I["Upload photos only after parent task is synced"]
  I --> J["Apply validated acknowledgements to Room"]
  J --> K["Synced or retryable/permanent failure state"]
~~~

### Session expiry and recovery flow

~~~mermaid
flowchart TD
  A["Sync request receives HTTP 401"] --> B["Clear only matching captured session"]
  B --> C["Preserve Room task/photo records"]
  B --> D["SessionManager StateFlow becomes invalid"]
  D --> E["MainActivity redirects to Login and clears protected back stack"]
  E --> F["Employee logs in successfully"]
  F --> G["Encrypted session is stored"]
  G --> H["Unique employee sync work is enqueued"]
  H --> I["Eligible pending records resume when constraints allow"]
~~~

## 6. Day 18 — Debug Monitoring and Session Expiry

- **Objectives:** Add observable session validity, redirect after HTTP 401, and record debugging/recovery behavior.
- **Implementation strategy:** SessionManager exposes validity as StateFlow; MainActivity collects it lifecycle-aware and navigates to Login while clearing protected navigation history.
- **Relevant source:** [SessionManager](../app/src/main/java/com/example/storevisitmanagement/data/SessionManager.kt), [MainActivity](../app/src/main/java/com/example/storevisitmanagement/MainActivity.kt), [navigation graph](../app/src/main/res/navigation/nav_graph.xml), [AuthRepository](../app/src/main/java/com/example/storevisitmanagement/data/repository/AuthRepository.kt), [SyncManager](../app/src/main/java/com/example/storevisitmanagement/data/sync/SyncManager.kt), and [debug log](DEBUG_LOG.md).
- **Acceptance criteria:** HTTP 401 from the sync path invalidates only the matching session; MainActivity redirects to Login; pending Room data remains and can sync after re-login.
- **Technical decisions:** Session data is encrypted and expiry is checked on restore/access. Worker credentials are captured for the employee and are not written to WorkManager input data.
- **Risks and challenges:** Background session invalidation must reach the UI safely; delayed WorkManager backoff can make a retry appear stalled.
- **Bug, root cause, and fix:** Before the fix, an HTTP 401 cleared the session in the background but the protected task screen remained visible because MainActivity did not observe session invalidation. SessionManager now exposes validity as StateFlow; MainActivity collects it lifecycle-aware, redirects to Login, and clears the protected back stack. SyncManager initialization was preserved.
- **Testing performed:** Developer-confirmed HTTP 401, automatic Login redirection, and successful synchronization after re-login. Historical mid-sync exercise did not conclusively interrupt an in-flight request.
- **Independent review and findings:** The Day 18 review accepted the fix with a minor observation about silently caught navigation exceptions. Historical Day 18 status remains **PARTIAL**. Dashboard/task screenshot evidence was later captured on Day 19, addressing that evidence gap; actual in-flight interruption, prolonged-backoff recovery, and FAILED-state monitoring remain unverified.
- **Completion status:** Session-expiry behavior was manually verified; the broader Day 18 runtime-monitoring objective remains partial.
- **Retrospective evidence:** [Session expiry recovery](screenshots/day19/10_session_expiry_recovery.png) is a Day 19 screenshot illustrating the flow, not a Day 18 capture. See [root-cause report](ROOT_CAUSE_REPORT.md) and [debug log](DEBUG_LOG.md).

## 7. Day 19 — Final Testing and Release Preparation

- **Objectives:** Stress-test offline work, run the recorded JVM/API checks, build Debug and Release variants, organize evidence, and prepare release documentation.
- **Implementation/verification strategy:** Run the planned offline workload for STR-003, observe server state and retry/recovery, record existing test/build outcomes, and capture evidence. No additional tests are implied by this retrospective.
- **Relevant source and reports:** [SyncWorker](../app/src/main/java/com/example/storevisitmanagement/data/sync/SyncWorker.kt), [mock-server API tests](../mock-server/test-api.js), [test report](TEST_REPORT.md), [debug log](DEBUG_LOG.md), [architecture](ARCHITECTURE.md), and [current status](CURRENT_STATUS.md).
- **Acceptance criteria and results:** Developer reported 100 offline tasks and 50 photos for STR-003, retained across restart and synchronized. Server checkpoint totals were 119 tasks and 58 photos including pre-existing records. Duplicate prevention was verified for the sampled client/server UUID and automated idempotency scenarios, not exhaustively across the stress dataset.
- **Testing performed:** JVM tests 10 passed, 0 failed, 0 skipped: SyncRetryPolicyTest 3, ExampleUnitTest 1, TaskValidationTest 6. Mock-server API tests 26 passed, 0 failed, 0 skipped. Debug and Release builds were reported successful.
- **Recovery result:** Day 19 synchronization recovery after connectivity restoration and re-login is **PASS (Recovery)**. The actual interruption of an in-flight request remains unverified. The manual device HTTP 500/200 WorkManager observation is distinct from automated API Test 22; see [debug log](DEBUG_LOG.md) and [test report](TEST_REPORT.md).
- **Risks and limitations:** Duplicate evidence covers one sampled client/server UUID plus automated idempotency cases, not all stress rows. Release APK remains unsigned. In-flight interruption, prolonged-backoff recovery, and FAILED-state monitoring remain unverified.
- **Bugs, root causes, review findings, and corrections:** No new application bug specific to Day 19 is established by the evidence. The debug log records an HTTP 404 from an apparently outdated running mock-server process; restarting the server resolved it. Retry troubleshooting also found a missing ADB reverse mapping and accumulated WorkManager backoff; restoring reachability and re-login allowed recovery. Documentation review corrected the overstated “zero duplicates” claim, stale screenshot references, release-artifact status, and commit/submission description in this retrospective. These are documentation corrections, not new sync tests.
- **Screenshots:** Sixteen genuine screenshots were recorded. They are linked in [test report](TEST_REPORT.md); dashboard/task-list screenshots are later retrospective evidence for earlier milestones.
- **APK evidence:** Developer-confirmed historical installation on November 28, 2026:
  command: adb install -r app/build/outputs/apk/debug/app-debug.apk
  result: “Performing Streamed Install / Success.”
  The installed Debug APK was 9,694,746 bytes. The Debug APK is not currently present at that build path; its absence now does not undo the historical installation result. The current Release artifact is app-release-unsigned.apk (4,384,561 bytes), unsigned and not distribution-ready. No APK rebuild was performed for this document.
- **Completion status:** Day 19 recorded build, test, stress, and evidence results. Final release signing and submission remain pending; this plan does not claim production readiness.

### Day 19 screenshot index

All paths below are relative to this doc folder and link to the committed evidence files:

1. [Photo preview](screenshots/day19/01_photo_preview.jpeg)
2. [Synced task list](screenshots/day19/02_synced_tasks.jpeg)
3. [Dashboard](screenshots/day19/03_dashboard.jpeg)
4. [Login](screenshots/day19/04_login.jpeg)
5. [Offline photos](screenshots/day19/05_offline_photos.png)
6. [Offline tasks](screenshots/day19/06_offline_tasks.png)
7. [Stress synchronization](screenshots/day19/07_stress_sync_success.png)
8. [WorkManager retry](screenshots/day19/08_workmanager_retry.png)
9. [Database synchronization state](screenshots/day19/09_database_sync_verified.png)
10. [Session expiry recovery](screenshots/day19/10_session_expiry_recovery.png)
11. [WorkManager success](screenshots/day19/11_workmanager_success.png)
12. [Server UUID verification](screenshots/day19/12_server_uuid_verification.png)
13. [JVM test results](screenshots/day19/13_jvm_unit_tests.png)
14. [API test results](screenshots/day19/14_api_test_results.png)
15. [APK files](screenshots/day19/15_apk_files.png)
16. [Build result](screenshots/day19/16_build_successful.png)

## 8. Verified Project Configuration and Git History

### Toolchain and SDK

Configuration references: [version catalog](../gradle/libs.versions.toml), [app build configuration](../app/build.gradle.kts), and [Gradle wrapper](../gradle/wrapper/gradle-wrapper.properties).

- AGP 9.5.2 with built-in Kotlin; KSP 2.3.14.
- Gradle wrapper 9.6.0; Java compile compatibility 17.
- compileSdk 37, targetSdk 37, minSdk 26.
- Room 2.8.5; Retrofit 2.11.0; OkHttp 4.12.0; Gson 2.11.0; WorkManager 2.9.1; Security Crypto 1.1.0; Lifecycle 2.8.7; Navigation 2.8.5; Coroutines 1.9.0; ExifInterface 1.4.2.

### Verified history and submission state

| Commit | Recorded history and branch reference |
|---|---|
| 85796d0 | Initial Android project |
| 1a1b8f2 | Milestone 1 dependency configuration |
| 6881d94 | Standalone mock REST server |
| e76ebf2 | Login and assigned-stores dashboard |
| 91877b8 | ADB reverse documentation; feature/store-visit-core history |
| 4c46081 | Verified merge commit for the earlier Day 16 Pull Request; local master/origin/master reference |
| 673b1b3 | Day 16 offline tasks, camera, and Room persistence; feature/day16-offline-tasks reference |
| 21df810 | Day 17 offline synchronization and retry recovery; feature/day17-sync reference |
| b5f0aac | Day 18 session-expiry fix and debug-monitoring documentation |
| 49ce2c9 | Day 19 documentation and screenshot evidence; feature/day18-debug-monitor and origin branch HEAD |

Historical Day 19 commit 49ce2c9 was followed by d770195, which committed the corrected instructions and development plan. HEAD and its tracked origin branch now point to d770195 on feature/day18-debug-monitor. The current documentation corrections remain pending submission. Git records Day 16 PR #1 merge 4c46081; later PR/merge status is unverified.

## 9. Existing Documentation and Evidence Links

- [Project README](../README.md)
- [Architecture and ER diagram](ARCHITECTURE.md)
- [Current status and limitations](CURRENT_STATUS.md)
- [Test report](TEST_REPORT.md)
- [Debug observations](DEBUG_LOG.md)
- [Root-cause report](ROOT_CAUSE_REPORT.md)
- [Standalone mock server setup](../mock-server/README.md)

Historical milestone evidence should be described as historical only when source documents say so. Day 19 screenshots linked in this plan are later illustrations for earlier milestones, not proof that the image was captured on the earlier milestone date.

## 10. Deliverables Checklist and Remaining Work

### Lifecycle deliverables

- [x] Initial Android project and build foundation recorded in Git history.
- [x] Day 15 login and assigned-store implementation recorded.
- [x] Day 16 offline task/photo implementation and database relationship diagram documented.
- [x] Day 17 synchronization implementation, test results, and recovery observations documented.
- [x] Day 18 session-expiry behavior and historical **PARTIAL** status documented.
- [x] Day 19 stress observations, 10 JVM results, 26 API results, build outcomes, and 16 genuine screenshots documented.
- [x] Historical Debug APK installation confirmed by the developer on November 28, 2026; current artifact availability is described separately above.
- [x] Database diagram is available in this retrospective and [architecture documentation](ARCHITECTURE.md).
- [x] Offline persistence evidence is linked in the [Day 19 screenshot index](#day-19-screenshot-index).
- [ ] Release APK signing remains pending; the current Release APK is unsigned.
- [x] Corrected instructions and development plan committed and pushed in d770195.
- [ ] Current documentation corrections await developer-controlled Git submission.

### Remaining verification observations

- Actual in-flight synchronization interruption remains unverified.
- Automatic recovery after prolonged WorkManager backoff remains unverified.
- FAILED-state monitoring demonstration remains unverified.


## Documentation completion record

Governance and traceability: [AGENTS](../AGENTS.md), [requirements](REQUIREMENTS.md), [decisions](DECISIONS_LOG.md), [review history](CODEX_REVIEW.md).

Day 19 evidence was committed and pushed in 49ce2c9; corrected instructions and development plan were committed and pushed in d770195. Current documentation corrections remain pending submission. Later PR/merge status is unverified; a description draft is not evidence of a created PR.

## 11. UI Animation Enhancement — Retrospective Update

This is a later presentation milestone on the existing application; it does not change the Day 15–19 functional scope or the Room/API/WorkManager architecture.

- **Implementation:** Activity/Fragment entrances and button feedback, login field and card errors, navigation transitions, dialog entrance, task checkbox feedback, photo thumbnail entrance, and a 2,000 ms full-screen confetti overlay. The overlay measures its own height to calculate particle travel and removes itself after completion.
- **Deletion motion:** ChildContentItemAnimator delegates item-root changes to DefaultItemAnimator and animates child content. The task-specific shrink/left-slide is marked only after a successful task deletion. Filter changes use the neutral default transition. The task list remains visible until removal animations finish before showing the empty state. Photo removal uses a child-content shrink/fade.
- **Completion event:** TaskViewModel emits a task ID plus unique action ID only after local completion succeeds and a confirmation read shows the task completed. The Fragment drops stale or duplicate events. Existing completion writes are not suppressed or serialized.
- **Crash investigation:** A device-reported Tmp detached view should be removed from RecyclerView before it can be recycled exception traced to cancelling the item-root ViewPropertyAnimator during RecyclerView rebinding. The correction separates custom child-content animation from RecyclerView root animation ownership. The latest runtime recurrence check remains unverified.
- **Reduced motion:** Custom/property animation entry points check ValueAnimator.areAnimatorsEnabled() where applicable; RecyclerView continues to manage item-root effects.
- **Manual evidence and build:** The developer reports manual testing complete and a latest Debug build successful in 44 seconds. Installation after that final build was not verified. The final independent Codex re-review of the latest corrections is pending.
- **Synchronization observation:** WorkManager did not synchronize immediately after reconnect; network constraints/backoff introduced a delay. Recovery was later observed after connectivity restoration and re-login. This remains an observation, not a scheduling guarantee.
- **Architecture decision:** No changes were made to Room, authentication, API, repository, camera processing, or synchronization/business logic. The existing architecture is preserved.

Source references: [ConfettiView](../app/src/main/java/com/example/storevisitmanagement/ui/util/ConfettiView.kt), [TaskListAdapter](../app/src/main/java/com/example/storevisitmanagement/ui/tasks/TaskListAdapter.kt), [TaskListFragment](../app/src/main/java/com/example/storevisitmanagement/ui/tasks/TaskListFragment.kt), [TaskViewModel](../app/src/main/java/com/example/storevisitmanagement/ui/tasks/TaskViewModel.kt), [LoginFragment](../app/src/main/java/com/example/storevisitmanagement/ui/auth/LoginFragment.kt), and [StoreListFragment](../app/src/main/java/com/example/storevisitmanagement/ui/stores/StoreListFragment.kt).

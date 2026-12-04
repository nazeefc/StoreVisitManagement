# StoreVisitManagement — Android Developer Bootcamp Week 4

## Project Overview
The **Store Visit Management System** is a robust Android application designed for field representatives to efficiently manage store visits, track merchandising, inventory, and audit tasks, capture photographic evidence, and operate seamlessly in offline environments. This project represents the core deliverable for **Android Developer Bootcamp Week 4**.

---

## Technology Stack
* **Language**: AGP 9.5.2 built-in Kotlin (KSP 2.3.14)
* **UI Toolkit**: Android XML Layouts with ViewBinding & Material Design 3 Components
* **Architecture**: MVVM (Model-View-ViewModel) + Repository Pattern
* **Local Persistence**: Jetpack Room (SQLite) 2.8.5 with KSP
* **Networking**: Retrofit 2.11.0, OkHttp 4.12.0, Gson 2.11.0
* **Asynchronous Processing**: Kotlin Coroutines & Flow (Lifecycle-aware collection)
* **Background Sync**: WorkManager (`work-runtime-ktx` 2.9.1) with network-constrained unique work
* **Secure Session**: EncryptedSharedPreferences (`security-crypto` 1.1.0) with token expiry
* **Camera & File Handling**: AndroidX Camera Intent (`ActivityResultContracts.TakePicture`), FileProvider, `ExifInterface`

---

## Architecture
The application follows modern Android architectural guidelines:
* **UI Layer (`ui/`)**: Fragments and Activities observe lifecycle-aware StateFlow from ViewModels, supporting lifecycle-aware state observation across configuration changes.
* **Data Layer (`data/`)**: Repositories abstract data sources, coordinating between remote REST services (`ApiClient`) and local Room storage (`AppDatabase`).
* **Offline-First Design**: Assigned stores are cached locally in Room to allow offline dashboard navigation, while task CRUD and photo evidence management operate entirely offline.
* **File Management**: Captured images are downsampled to a maximum dimension of 1280px, compressed to JPEG at 80% quality on `Dispatchers.IO`, and stored in app-private internal storage (`filesDir/photos/`), with absolute paths referenced securely in Room.

---

## Day 15 Progress
* **Authentication**: Employee login and secure logout with in-memory session token management (`SessionManager`).
* **REST Integration**: Fully integrated with a standalone Node.js Mock REST Server.
* **Assigned Stores Dashboard**: Fetches and displays assigned stores with live search filtering by name, code, and address.
* **UI Theme**: Professional Premium Light Theme featuring off-white backgrounds (`#F8FAFC`), white cards, and royal-blue (`#2563EB`) / indigo (`#4F46E5`) accents.

---

## Day 16 Progress
* **Offline Task Management**: Create, edit, complete/reopen, filter, and delete tasks associated with specific assigned stores.
* **Room Persistence**: Full local persistence for stores, tasks, and photo references surviving app restarts.
* **Photo Evidence**: Camera capture, background compression, multiple photo attachments per task, thumbnail rendering, and fullscreen photo preview.
* **Validation & Polish**: Task title and description length validation, confirmation dialogs for deletions, and a polished enterprise task management UI.

---

## Database ER Diagram

```mermaid
erDiagram
    STORES ||--o{ TASKS : "contains"
    TASKS ||--o{ PHOTOS : "has evidence"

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
        TEXT storeId FK "Indexed"
        TEXT employeeId "Indexed"
        TEXT title
        TEXT description
        TEXT category
        INTEGER isCompleted "Boolean 0 or 1"
        INTEGER createdAt
        INTEGER updatedAt
        TEXT syncStatus "PENDING SYNCED FAILED"
        INTEGER isDeleted "Boolean soft-delete"
        INTEGER lastSyncedAt "Nullable"
    }

    PHOTOS {
        TEXT id PK
        TEXT taskId FK "Indexed"
        TEXT localFilePath
        INTEGER createdAt
        TEXT syncStatus "PENDING SYNCED FAILED"
        INTEGER isDeleted "Boolean soft-delete"
        INTEGER lastSyncedAt "Nullable"
    }
```

### Explanation of Relationships
* **One-to-Many (`STORES` to `TASKS`)**: Each store contains multiple tasks linked via `storeId`. Deleting a store cascades deletion to its associated tasks (`ON DELETE CASCADE`).
* **One-to-Many (`TASKS` to `PHOTOS`)**: Each task has multiple photo evidence records linked via `taskId`. Deleting a task cascades deletion to its Room photo records (`ON DELETE CASCADE`).
* **Employee Ownership**: `TaskEntity` includes `employeeId` and `StoreEntity` includes `assignedEmployeeId` to enforce strict multi-employee data isolation.
* **Storage Strategy**: Relational metadata resides in Room SQLite, while compressed JPEG binaries reside in app-private internal storage (`filesDir/photos/`).

---

## Setup and Run Instructions
1. **Mock Server**: Navigate to the `mock-server/` directory, install dependencies (`npm install`), and start the mock server (`node server.js`).
2. **Android Studio**: Open the `StoreVisitManagement` project root in Android Studio (Arctic Fox or newer).
3. **ADB Reverse**: Connect your physical Android device or emulator, and execute:
   ```bash
   adb reverse tcp:8080 tcp:8080
   ```
4. **Run**: Build and run the `app` module on your device or emulator (`:app:assembleDebug`).

---

## Manual Testing Evidence

All manual test cases have been executed and confirmed by the developer on a physical Android device:

| Test Case | Status | Notes |
|---|---|---|
| Employee Login & Store Dashboard | **VERIFIED** | Successfully authenticates and loads assigned stores. |
| Store Live Search | **VERIFIED** | Filters assigned stores locally by name, code, and address. |
| Task Creation & Validation | **VERIFIED** | Rejects blank titles; creates valid tasks and saves to Room. |
| Task Editing & Completion | **VERIFIED** | Updates details and toggles task completion status seamlessly. |
| Filter Tabs (All / Pending / Completed) | **VERIFIED** | Dynamically filters task cards based on completion state. |
| Offline Task Creation | **VERIFIED** | Creates and saves tasks locally without internet or server connection. |
| Offline Camera Capture & Attachment | **VERIFIED** | Captures photos via camera intent and attaches to tasks offline. |
| Photo Thumbnail & Fullscreen Preview | **VERIFIED** | Displays 72dp thumbnails and opens full-size preview dialog. |
| Individual Photo Deletion | **VERIFIED** | Removes photo records and physical files with confirmation dialog. |
| App Close & Reopen Persistence | **VERIFIED** | Tasks and attached photos remain fully intact after closing and reopening the app. |
| Offline Access (Mock Server Stopped) | **VERIFIED** | Tasks and photos fully accessible with internet disabled and mock server stopped. |
| Process-Death Session Limitation | **HISTORICAL — SUPERSEDED** | Day 16 used in-memory sessions. Day 17 introduced encrypted persistent sessions that restore valid, unexpired sessions across process restart. |

---

## Bug Report and Resolution
* **Observed Issue**: Captured JPEG files existed in private storage and Room records were correctly linked, but photo thumbnails failed to render beneath tasks.
* **Root Cause**: RecyclerView ViewHolder binding relied on `findViewTreeLifecycleOwner()`, which could return `null` prior to view attachment, causing coroutine collection to abort.
* **Resolution**: Explicitly passed the Fragment's `viewLifecycleOwner` into `TaskListAdapter` and `PhotoAdapter`, implemented lifecycle-safe Flow collection (`repeatOnLifecycle`), added background bitmap decoding (`Dispatchers.IO`), and ensured recycling job cancellation (`loadJob?.cancel()`).
* **Verification**: User confirmed both photo thumbnails rendered successfully on the physical device.

---

## Independent Codex Review & Project Governance
* **Governance & AI Instructions**: Maintained in [AGENTS.md](AGENTS.md) (detailing the Gemini Agent + Codex review workflow and noting the alternative-tool workflow regarding Cursor without falsely claiming Cursor compliance).
* **Architectural Decision Records (ADRs)**: Documented in [doc/DECISIONS_LOG.md](doc/DECISIONS_LOG.md).
* **Codex Review Report & Resolutions**: Consolidated in [doc/CODEX_REVIEW.md](doc/CODEX_REVIEW.md).
* **Review scope**: Historical verdicts apply only to their reviewed milestone. See the separated review history; no combined project verdict is claimed.
* **Known Limitations & Low-Severity Server Lock Note**:
  1. Failed physical file cleanup may leave an orphan JPEG in internal storage.
  2. A task completion database error may hide the task list temporarily.
  3. **Historical Session Persistence Limitation (Day 16)**: Session tokens were originally held in memory. This limitation was superseded by Day 17 encrypted persistent session storage using EncryptedSharedPreferences. Valid, unexpired sessions can be restored across process restart. Expired or invalid sessions require reauthentication.
  4. **Low-Severity Server Lock**: In `mock-server/server.js`, if exclusive lock creation succeeds but writing the PID record fails, startup may leave a stale database lock. Manual recovery requires verifying that no related server or reset process is running before removing `database.sqlite.lock`.
  5. Existing JVM tests have limited production-code coverage.

---

## Historical Build and Test Results
* **Gradle Build**: **SUCCESSFUL** (`:app:assembleDebug`).
* **Unit Tests**: **7 passed, 0 failed** (`TaskValidationTest` covering title/description validation, filtering, sync field defaults, dimension sampling, and canonical path validation).
* **Mock Server Tests**: **22 passed, 0 failed** (includes Day 17 sync, idempotency, and failure-retry coverage).
* **Git Diff Check**: Passed with zero whitespace errors.
* **APK Location**: `app/build/outputs/apk/debug/app-debug.apk`

---

## Day 17 — Offline Synchronization

### Objectives and implementation
Day 17 extends the offline task and photo workflow with background synchronization after connectivity returns.

- Room remains the source of truth for task and photo records. Local creates, edits, completion changes, and deletions remain available offline.
- SyncManager enqueues unique WorkManager work per employee with a CONNECTED network constraint. Login, app entry with a restored session, and local changes schedule work.
- SyncWorker sends task updates and tombstones before photo uploads. Photos upload only after their parent task has been acknowledged.
- Existing UUIDs remain stable across retries. Task acknowledgements are conditional on the sent updatedAt still matching the current Room row, so an edit made during upload stays pending.
- Encrypted session storage retains the employee, token, and expiry across process restart. A sync 401 clears the matching session but leaves Room records intact; successful re-login schedules sync again.
- This encrypted persistence supersedes the original in-memory session behavior noted in the historical Day 15/16 documentation.

### Offline synchronization architecture

```mermaid
graph LR
  UI["Task and photo UI"] --> VM["TaskViewModel"]
  VM --> Repo["TaskRepository"]
  Repo --> Room[("Room database")]
  Repo --> Files["App-private photo files"]
  Repo --> WM["SyncManager"]
  WM --> Worker["WorkManager SyncWorker"]
  Worker --> Room
  Worker --> Retrofit["Android Retrofit and OkHttp"]
  Retrofit --> Server["Separate laptop mock REST server"]
  Server --> SQLite[("Server SQLite")]
  Server --> Uploads["Server upload directory"]
```

### Room schema for synchronization

The non-destructive v1-to-v2 migration adds these columns to existing task and photo rows. It preserves the existing store, task, and photo data.

| Table | Day 17 synchronization fields | Identity and ownership |
|---|---|---|
| tasks | syncStatus (PENDING / SYNCED / FAILED), isDeleted, lastSyncedAt; updatedAt remains the task revision value | id is the stable client UUID; storeId and employeeId remain scoped |
| photos | syncStatus (PENDING / SYNCED / FAILED), isDeleted, lastSyncedAt | id is the stable client UUID; taskId links the parent task; localFilePath points to app-private storage |

Photo uploads are selected only for tasks that have synced. Tombstoned task rows remain local until the server acknowledges deletion; then Room removes the task and its child photo records.

### Day 17 acceptance criteria

- Offline task edits, completion changes, task/photo references, and photo files remain available in Room/app-private storage across process restart.
- WorkManager waits for connectivity, sends tasks before photos, and resumes eligible pending records after reconnection.
- Transient request failures retry with exponential backoff; retrying the same UUID does not create another server record.
- A newer local edit remains pending if an older upload is acknowledged; stale/conflicting server timestamps are rejected.
- Task and photo deletion tombstones are acknowledged without exposing deleted records to another employee.
- A 401 preserves pending Room data; re-login schedules sync for the active employee.

### Sync states and retry behavior

```mermaid
stateDiagram-v2
  [*] --> Pending
  Pending --> Queued: Local change or login
  Failed --> Queued: Later enqueue or re-login
  Queued --> WaitingForNetwork: CONNECTED constraint unmet
  WaitingForNetwork --> UploadingTasks: Network connected
  UploadingTasks --> UploadingPhotos: Task acknowledgements received
  UploadingPhotos --> Synced: Upload and deletion acknowledgements received
  UploadingTasks --> Backoff: I/O timeout, HTTP 408, 429, or 5xx
  UploadingPhotos --> Backoff: I/O timeout, HTTP 408, 429, or 5xx
  Backoff --> WaitingForNetwork: WorkManager exponential backoff
  UploadingTasks --> Failed: Permanent validation or conflict response
  UploadingPhotos --> Failed: Permanent validation response
  UploadingTasks --> SessionRecovery: HTTP 401
  UploadingPhotos --> SessionRecovery: HTTP 401
  SessionRecovery --> Queued: Re-login enqueues unique employee work
  UploadingTasks --> Pending: Local revision changed before acknowledgement
```

WorkManager uses the existing exponential backoff configuration (10-second initial delay). Network I/O failures and HTTP 408, 429, and 5xx responses retry. Permanent client errors remain marked FAILED rather than retrying indefinitely. Unexpected failures receive at most three bounded retries, then return failure while the Room data remains available.

### API flow, retries, and duplicate prevention

The Android client uses Retrofit/OkHttp. The laptop server is a separate Node.js/Express process with SQLite and persistent uploaded files.

| Request | Purpose |
|---|---|
| POST /api/v1/auth/login and /api/v1/auth/logout | Create and revoke the employee session |
| GET /api/v1/stores | Fetch stores assigned to the authenticated employee |
| POST /api/v1/tasks/sync | Create/update tasks or send task tombstones |
| POST /api/v1/photos/upload | Upload a photo after its parent task is synced |
| POST /api/v1/photos/delete | Send a photo tombstone; 404 is treated as already deleted |
| POST /api/v1/tasks/delete | Server task-delete route; the worker sends task tombstones through tasks/sync |

Example task request:

```json
{
  "tasks": [
    {
      "id": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d",
      "store_id": "STR-001",
      "title": "Check Shelf Inventory",
      "description": "Aisle 3 check",
      "category": "INVENTORY",
      "is_completed": 0,
      "is_deleted": 0,
      "created_at": 1760000000000,
      "updated_at": 1760000000000
    }
  ]
}
```

The server uses the existing task/photo UUID as the SQLite primary key and photo filename basis. Replaying the same task payload or photo UUID acknowledges the existing record rather than creating another. A strictly newer updatedAt can replace server task state. An identical payload at the same timestamp is acknowledged; a stale or conflicting equal-timestamp payload receives HTTP 409. Local task acknowledgement updates Room only if the sent updatedAt still matches the current row.

Deleting a task sends `is_deleted = 1`. A SQLite trigger atomically tombstones its child server photo rows when the task tombstone is accepted. Individual photo deletion also sends a tombstone. Physical server image cleanup is not implemented in this milestone.

### Manual device evidence

The following evidence was collected manually before the final Day 17 corrections:

- Created tasks and captured photos while offline; previewed photos offline.
- Confirmed pending data remained after force-stop and restart.
- Restored connectivity and observed automatic synchronization.
- Network Inspector showed HTTP 500 followed by HTTP 200. The error response was “Simulated 500 server error for retry testing.” The failed request took 62 ms; the successful request took 39 ms.
- Checked the server SQLite database after the observed retry; no duplicate task was present in that observed case.
- Edited a task offline and confirmed its UUID stayed the same.
- Deleted a task offline and confirmed `is_deleted = 1`.
- Restored synchronization after re-login.

These observations describe tested runs and do not replace tests that remain unverified below.

### Debugging log

- An HTTP 404 came from an apparently outdated mock-server process. Restarting the server resolved it.
- Retry checks initially lacked the ADB reverse mapping. WorkManager backoff had also accumulated during repeated attempts.
- After restoring the mapping/connectivity and re-logging in, synchronization recovered.

### Independent review and corrections

The independent Codex review returned **REVISION REQUIRED**. It identified a Room text-default mismatch, missing child-photo tombstones on task deletion, equal-timestamp stale-overwrite risk, and worker exceptions that could be incorrectly reported as success. Corrections aligned Room defaults with `MIGRATION_1_2`, added migration-preservation tests, atomically tombstoned server child photos, rejected stale/conflicting timestamps while accepting identical retries, and classified transient, permanent, and bounded unexpected worker errors.

No independent Codex re-review has been performed after these corrections.

### Latest verification reported for Day 17

- Android debug build: successful.
- Android JVM unit tests: 10 passed, 0 failed, 0 skipped.
- Mock-server API tests: 26 passed, 0 failed, 0 skipped.
- `git diff --check` and `git diff --cached --check`: reported passed.

### Known limitations at the Day 17 review point

- Immediate UI navigation after session expiry was deferred to Day 18.
- Physical server image cleanup is deferred.
- A separate Worker-level lost-acknowledgement test was not performed.
- The manual evidence above was collected before the final Day 17 corrections.
- Independent Codex re-review after those corrections remains outstanding.

### Project status and Day 18 next steps

Day 17 implementation and the listed verification were completed as reported; the post-correction independent review remains outstanding. Day 18 focuses on debugging and monitoring: add clear sync diagnostics without logging tokens or credentials, verify session-expiry UI handling, and repeat retry/re-login scenarios on a device while observing WorkManager and network behavior.

---

## Day 18 — Debug Monitoring & Session Expiry Fix

### Objectives and Implementation
Day 18 addresses runtime monitoring, session expiry handling, and robust network failure recovery.

- **Session-Expiry Fix**: Resolved the defect where HTTP 401 responses left users stranded on protected task screens. `SessionManager` now exposes `isSessionValid` as a `StateFlow`, which `MainActivity` observes via lifecycle-aware collection (`repeatOnLifecycle`) to automatically navigate to Login and clear the protected back stack.
- **Network Failure & Recovery**: Verified offline task creation, automatic synchronization upon reconnection, HTTP 500 retry recovery, socket timeout handling (15s threshold), and process termination persistence. Mid-sync recovery was partial; the actual in-flight interruption was not conclusively verified.

### Historical Manual Testing Evidence — November 27, 2026 (Physical Device)
- Task creation, editing, and completion: **PASS** (**VERIFIED**)
- All, Pending, and Completed filters: **PASS** (**VERIFIED**)
- Offline task creation & persistence: **PASS** (**VERIFIED**)
- Offline camera capture & photo attachment: **PASS** (**VERIFIED**)
- Photo thumbnail & fullscreen preview: **PASS** (**VERIFIED**)
- App close & reopen persistence: **PASS** (**VERIFIED**)
- Offline access (internet disabled & mock server stopped): **PASS** (**VERIFIED**)
- Network failure & recovery (ADB reverse toggle): **PASS** (**VERIFIED**)
- HTTP 500 failure & retry recovery: **PASS** (**VERIFIED**)
- Server timeout handling (15s threshold): **PASS** (**VERIFIED**)
- Session expiry automatic login redirection: **VERIFIED**
- Process kill & restart: **PASS** (**VERIFIED**)
- Mid-sync interruption: **PARTIAL**

### Independent Review & Verification
- **Gradle Build**: Successful (`:app:assembleDebug`).
- **Unit Tests**: 10 passed, 0 failed (`TaskValidationTest`).
- **Mock Server Tests**: 26 passed, 0 failed, 0 skipped (node mock-server/test-api.js executed November 28, 2026).
- **Git Diff Check**: Passed with zero whitespace errors.
- **Codex Verdict**: **PASS WITH MINOR OBSERVATION** (Note: only reported Day 18 observation is silently caught navigation exceptions).
- **Outstanding Monitoring Verification**: Actual in-flight interruption, automatic recovery after prolonged backoff, and a failed-state monitoring demonstration remain unverified. Genuine Day 19 dashboard and task-list screenshots are now available; they were captured later and do not change the historical Day 18 result.

---

## Day 19 — Final Testing & Release Readiness

### Objectives & Scope
Day 19 covered stress testing with 100 offline tasks and 50 photos for store `STR-003`, Debug and Release APK builds, screenshot evidence, and project documentation (`doc/ARCHITECTURE.md`, `doc/CURRENT_STATUS.md`, `doc/TEST_REPORT.md`).

### Deliverables & Evidence
- **Stress-Test Evidence**: The 100 offline tasks and 50 photos were created for `STR-003` (Apex Express Bay), retained across restart, and synchronized. The server checkpoint showed 119 tasks and 58 photos including pre-existing records. Duplicate prevention was observed for the specifically checked UUID and covered by automated idempotency tests; the evidence does not establish a global zero-duplicates result across every stress-test record.
- **Screenshots**: Actual Day 19 evidence is under `doc/screenshots/day19/`: [03_dashboard.jpeg](doc/screenshots/day19/03_dashboard.jpeg), [02_synced_tasks.jpeg](doc/screenshots/day19/02_synced_tasks.jpeg), [06_offline_tasks.png](doc/screenshots/day19/06_offline_tasks.png), [05_offline_photos.png](doc/screenshots/day19/05_offline_photos.png), and [12_server_uuid_verification.png](doc/screenshots/day19/12_server_uuid_verification.png). The Day 19 evidence directory contains 16 screenshots; earlier placeholder screenshot references have been removed.
- **APK Artifacts**:
  - Debug APK: `app/build/outputs/apk/debug/app-debug.apk` — 9,694,746 bytes; debug-signed.
  - Release APK: `app/build/outputs/apk/release/app-release-unsigned.apk` — 4,384,561 bytes; unsigned and not ready for distribution.
- **Testing Results**: JVM unit tests: 10 passed, 0 failed, 0 skipped. Mock-server API tests: 26 passed, 0 failed, 0 skipped.

## Daily Progress
* **Day 15**: Employee authentication, REST API integration, Assigned Stores Dashboard, and store search.
* **Day 16**: Offline task CRUD, Room persistence, camera capture, JPEG compression, photo evidence management, UI polish, and physical-device testing.
* **Day 17**: Offline-first WorkManager synchronization, persistent encrypted session, retry and recovery, server idempotency, timestamp conflict handling, and deletion tombstones.
* **Day 18 — PARTIAL**: Session-expiry fix implemented and manually verified. Historical mid-sync interruption remained partial; actual in-flight interruption, prolonged-backoff recovery, and FAILED-state monitoring remain unverified.
* **Day 19**: Stress testing, Debug and unsigned Release APK builds, documentation, and screenshot evidence were completed as reported. Final release signing remains incomplete.

---

## Remaining Submission Tasks
* Verify actual in-flight interruption, prolonged-backoff recovery, and FAILED-state behavior.
* Sign and verify the Release APK before distribution; current artifact is `app-release-unsigned.apk`.
* Complete final submission review and then handle Git submission separately.


## Documentation completion record

Governance and traceability: [AGENTS](AGENTS.md), [requirements](doc/REQUIREMENTS.md), [decisions](doc/DECISIONS_LOG.md), [review history](doc/CODEX_REVIEW.md).

Day 19 evidence was committed and pushed in 49ce2c9; corrected instructions and development plan were committed and pushed in d770195. Current documentation corrections remain pending submission. Later PR/merge status is unverified; a description draft is not evidence of a created PR.

Historical developer-confirmed installation on November 28, 2026: `adb install -r app/build/outputs/apk/debug/app-debug.apk` returned `Performing Streamed Install` and `Success`. The installed Debug APK was 9,694,746 bytes. Connectivity was subsequently restored and the developer confirmed the app worked. Current filesystem inspection finds no Debug APK at that path; this does not invalidate the historical installation. The unsigned Release APK remains present at `app/build/outputs/apk/release/app-release-unsigned.apk`, 4,384,561 bytes.

Connectivity restoration and re-login recovery are distinct observations. Day 18 remains historically PARTIAL; Day 19 is PASS (Recovery), without verified actual in-flight interruption. Manual device HTTP 500/200 recovery is separate from automated API Test 22. Duplicate evidence uses [client UUID](doc/screenshots/day19/09_database_sync_verified.png) and [server UUID](doc/screenshots/day19/12_server_uuid_verification.png), covering a sampled UUID and automated cases, not the full stress dataset. The workload was 100 tasks and 50 photos for STR-003; server totals 119/58 include previous records.

## UI Animation Enhancement

This milestone adds presentation-only motion to the existing Android app. The MVVM, Room, authentication, API, repository, camera processing, and WorkManager behavior remain in place.

- **Confetti and completion:** A full-screen overlay animates colourful particles for 2,000 ms. Its travel distance is based on the overlay height. A unique action ID is paired with the task ID; the event is emitted only after a successful local completion update and confirmation read.
- **Task and photo removal:** A child-content animator uses shrink/fade and a leftward slide for a task row only after deletion succeeds. Photo removal uses shrink/fade. RecyclerView's DefaultItemAnimator retains ownership of item roots and position changes. Filter-driven task removals use the default transition, and the empty-state panel waits for removal animations to finish.
- **Login errors:** Material TextInputLayout errors style invalid/empty fields. Invalid credentials retain the existing message and shake; network/server errors animate the login card without labeling the entered credentials invalid.
- **Other motion:** Existing screen/list entrances, navigation transitions, and button interactions use view or RecyclerView animations. Custom motion checks whether system animators are enabled before starting.

### Animation milestone verification

The developer reports manual testing for this milestone is complete. The latest Debug APK build was reported successful in 44 seconds. The APK was not installed again after that final build, and a final independent Codex re-review of these latest corrections remains pending. The reported completion is not an independently executed test result.

During synchronization observations, WorkManager did not run immediately after connectivity was restored; the developer observed a delay while the network constraint/backoff conditions settled. Synchronization subsequently recovered after connectivity restoration and re-login. This is an observation, not a guarantee of immediate WorkManager execution.

### RecyclerView crash and correction

A reported crash occurred when binding a task checkbox: IllegalArgumentException: Tmp detached view should be removed from RecyclerView before it can be recycled. The trace pointed to cancellation of the item root's ViewPropertyAnimator while RecyclerView's DefaultItemAnimator was managing that root. The correction keeps root animation ownership with DefaultItemAnimator; the custom removal effect animates child content and resets only its own child animation. The latest corrections also restrict the task-specific effect to confirmed task deletion and defer the empty state until removal animations finish. Runtime crash recurrence has not been independently retested after these changes.

# Architectural Decisions — Retrospective Record

These decisions are reconstructed from current source and [development history](DEVELOPMENT_PLAN.md), not dated original ADRs. No undocumented alternatives are attributed to historical developers. Verification below is historical; documentation work reruns no tests. See [requirements](REQUIREMENTS.md) and [review history](CODEX_REVIEW.md).

## ADR-01: Kotlin, XML and ViewBinding

- **Context:** Existing Android UI needed typed view access.
- **Selected approach:** Use configured built-in Kotlin with XML/ViewBinding.
- **Rationale:** Preserves established UI and build configuration.
- **Trade-offs:** Binding lifecycle still requires care.
- **Implementation:** [source](../app/build.gradle.kts).
- **Verification status:** Historical Debug/Release builds succeeded.

## ADR-02: MVVM and repositories

- **Context:** UI, persistence and network responsibilities need separation.
- **Selected approach:** Use ViewModels and repositories.
- **Rationale:** Matches current code organization.
- **Trade-offs:** Separation alone does not prove leak freedom.
- **Implementation:** [source](../app/src/main/java/com/example/storevisitmanagement/data/repository/TaskRepository.kt).
- **Verification status:** Source structure; limited JVM production coverage.

## ADR-03: Retrofit and OkHttp

- **Context:** Android needs REST requests.
- **Selected approach:** Keep both clients inside Android.
- **Rationale:** Centralizes request/response handling.
- **Trade-offs:** Backend reachability is still required.
- **Implementation:** [source](../app/src/main/java/com/example/storevisitmanagement/data/remote/ApiClient.kt).
- **Verification status:** Login and synchronization manually observed.

## ADR-04: Standalone mock server

- **Context:** Bootcamp needs repeatable backend data.
- **Selected approach:** Node.js/Express with persistent SQLite and uploads.
- **Rationale:** Separates laptop runtime from APK.
- **Trade-offs:** Local mock is not production infrastructure.
- **Implementation:** [source](../mock-server/server.js).
- **Verification status:** 26 API tests historically passed.

## ADR-05: ADB reverse

- **Context:** Physical device loopback must reach laptop.
- **Selected approach:** Map tcp:8080 through ADB reverse.
- **Rationale:** Supports configured localhost URL.
- **Trade-offs:** Mapping loss breaks reachability.
- **Implementation:** [source](../mock-server/README.md).
- **Verification status:** Mapping failure and restoration recorded in DEBUG_LOG.

## ADR-06: Room persistence

- **Context:** Tasks must survive offline restart.
- **Selected approach:** Room local source of truth and non-destructive migration.
- **Rationale:** Preserves relationships and pending data.
- **Trade-offs:** Schema changes require compatible defaults.
- **Implementation:** [source](../app/src/main/java/com/example/storevisitmanagement/data/local/AppDatabase.kt).
- **Verification status:** Manual restart persistence; no migration execution claim.

## ADR-07: Camera and compression

- **Context:** Capture evidence without retaining huge raw images.
- **Selected approach:** TakePicture, FileProvider and background JPEG compression.
- **Rationale:** Uses system camera and limits stored image size.
- **Trade-offs:** Camera lifecycle and memory need care.
- **Implementation:** [source](../app/src/main/java/com/example/storevisitmanagement/util/ImageUtils.kt).
- **Verification status:** Offline capture and preview manually observed.

## ADR-08: Private photo files

- **Context:** Photos must be accessible offline.
- **Selected approach:** Store bytes in filesDir/photos and references in Room.
- **Rationale:** No remote host needed for preview.
- **Trade-offs:** Failed cleanup can leave orphan files.
- **Implementation:** [source](../app/src/main/java/com/example/storevisitmanagement/data/repository/TaskRepository.kt).
- **Verification status:** Manual offline preview and deletion observed.

## ADR-09: Employee-specific WorkManager

- **Context:** Offline changes need later upload.
- **Selected approach:** CONNECTED unique work with APPEND_OR_REPLACE per employee.
- **Rationale:** Durable scheduling bound to employee.
- **Trade-offs:** No guaranteed immediate run.
- **Implementation:** [source](../app/src/main/java/com/example/storevisitmanagement/data/sync/SyncManager.kt).
- **Verification status:** Reconnect recovery manually observed.

## ADR-10: Stable UUIDs

- **Context:** Retries may repeat accepted requests.
- **Selected approach:** Reuse task/photo UUIDs and server identity constraints.
- **Rationale:** Supports idempotent retries.
- **Trade-offs:** Sample evidence is not exhaustive dedup proof.
- **Implementation:** [source](../mock-server/server.js).
- **Verification status:** Sampled UUID and automated idempotency cases.

## ADR-11: Encrypted sessions

- **Context:** Valid sessions need restoration after restart.
- **Selected approach:** Keystore-backed EncryptedSharedPreferences; opaque tokens.
- **Rationale:** Preserves valid session without storing passwords.
- **Trade-offs:** Expiry still requires reauthentication.
- **Implementation:** [source](../app/src/main/java/com/example/storevisitmanagement/data/SessionManager.kt).
- **Verification status:** Historical restore/re-login observations.

## ADR-12: Captured employee/token isolation

- **Context:** Account can change during work.
- **Selected approach:** Worker captures matching credentials and employee.
- **Rationale:** Avoids using a later account's bearer token.
- **Trade-offs:** Authorization still depends on server checks.
- **Implementation:** [source](../app/src/main/java/com/example/storevisitmanagement/data/sync/SyncWorker.kt).
- **Verification status:** Source inspection; not every race empirically tested.

## ADR-13: Retry and backoff

- **Context:** Network and server failures can be transient.
- **Selected approach:** Retry I/O, 408/429/5xx; exponential backoff; bounded unexpected failures.
- **Rationale:** Allows recovery without endless permanent-error retries.
- **Trade-offs:** Long backoff can delay perceived recovery.
- **Implementation:** [source](../app/src/main/java/com/example/storevisitmanagement/data/sync/SyncRetryPolicy.kt).
- **Verification status:** 3 JVM retry-policy tests; manual timeout/500 recovery.

## ADR-14: Timestamp conflicts

- **Context:** Edits can race retries and acknowledgements.
- **Selected approach:** Reject stale/conflicting equal timestamps; accept identical retry; conditional local ack.
- **Rationale:** Keeps newer local edits pending.
- **Trade-offs:** Wall-clock revision mechanism has limits.
- **Implementation:** [source](../mock-server/server.js).
- **Verification status:** Historical API conflict regression results.

## ADR-15: Deletion tombstones

- **Context:** Offline deletes must reach server.
- **Selected approach:** Persist isDeleted and send tombstone; server trigger updates child photos.
- **Rationale:** Retains deletion intent until acknowledgement.
- **Trade-offs:** Physical server image cleanup deferred.
- **Implementation:** [source](../mock-server/server.js).
- **Verification status:** Actual trg_server_task_tombstone_photos trigger; API deletion regression recorded.

## ADR-16: Four-stage ordering

- **Context:** Parents and deletions have dependencies.
- **Selected approach:** Photo deletes, task tombstones, ordinary tasks, eligible photo uploads.
- **Rationale:** Preserves parent-before-upload dependency.
- **Trade-offs:** Failure can delay later stages.
- **Implementation:** [source](../app/src/main/java/com/example/storevisitmanagement/data/sync/SyncWorker.kt).
- **Verification status:** Source ordering and manual sync observations.

## ADR-17: StateFlow session navigation

- **Context:** 401 previously left protected screen visible.
- **Selected approach:** Lifecycle-aware MainActivity observation clears protected stack.
- **Rationale:** Connects background invalidation to UI.
- **Trade-offs:** Navigation exceptions remain silently caught.
- **Implementation:** [source](../app/src/main/java/com/example/storevisitmanagement/MainActivity.kt).
- **Verification status:** 401 redirect and re-login verified; Day 18 overall PARTIAL.

## ADR-18: Gemini and Codex governance

- **Context:** AI changes need approval and independent review.
- **Selected approach:** Android Studio Gemini plus mandatory independent Codex review.
- **Rationale:** Developer retains scope and Git control.
- **Trade-offs:** Cursor substitution acceptance is unconfirmed.
- **Implementation:** [source](../AGENTS.md).
- **Verification status:** Documented workflow; not a claim of trainer acceptance.

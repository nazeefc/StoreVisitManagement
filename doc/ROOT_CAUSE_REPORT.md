# StoreVisitManagement — Day 18 Root Cause Report

## 1. Failure Scenarios Tested & Recovery Outcomes
- **Session Expiry on 401**: When the server revokes or expires a session token, subsequent sync requests return HTTP 401 Unauthorized.
  - *Recovery Outcome*: Fixed and verified via `MainActivity` lifecycle observation and `SessionManager` StateFlow, automatically redirecting the user to Login and clearing the protected back stack.
- **Network Failure & Recovery**: Disconnecting server reachability (removing ADB reverse mapping).
  - *Recovery Outcome*: Tasks remained Pending locally; restoring server reachability allowed WorkManager to automatically synchronize pending records.
- **HTTP 500 Failure**: Triggering mock server failure simulation.
  - *Recovery Outcome*: Initial request returned HTTP 500 (triggering retry while records remained `PENDING`); subsequent retry recovered successfully with HTTP 200.
- **Server Timeout**: Suspending Node.js mock server process.
  - *Recovery Outcome*: Requests timed out after OkHttp timeout threshold (15s) without crashing; resuming server allowed automatic synchronization.
- **Process Termination**: Force-stopping application offline.
  - *Recovery Outcome*: Pending data remained safe in Room and private storage; reconnecting synced successfully.
- **Mid-sync Interruption**: Attempted network disconnection during active synchronization.
  - *Recovery Outcome*: Partially verified; manual recovery succeeded after re-login, but exact in-flight interruption recovery was not conclusively verified.

## 2. Synchronization Interruption, Retry, Recovery & Failed-State Flow

```mermaid
flowchart TD
    A["Enqueue employee-specific WorkManager job"] --> B["Wait for CONNECTED network constraint"]
    B --> C{"Valid matching employee session?"}

    C -->|No| D["Stop worker: Result.success"]
    C -->|Yes| E["Process four stages in order"]

    E --> F["1. Pending photo deletions"]
    F --> G["2. Task deletion tombstones"]
    G --> H["3. Ordinary task synchronization"]
    H --> I["4. Photo uploads for SYNCED parent tasks"]

    I --> J["Apply response handling below to every applicable request"]

    J --> K{"Request outcome"}

    K -->|Valid acknowledgement| L["Apply operation-specific Room changes"]
    L --> M["Photo deletion: remove acknowledged record and attempt file cleanup"]
    L --> N["Task tombstone: delete only if revision matches"]
    L --> O["Ordinary task: mark SYNCED only if ID acknowledged and revision matches"]
    L --> P["Photo upload: mark SYNCED only if acknowledgement matches photo ID"]

    M --> Q["Continue remaining eligible operations"]
    N --> Q
    O --> Q
    P --> Q

    K -->|IOException or HTTP 408, 429, 5xx| R["Return Result.retry"]
    R --> S["Exponential backoff: initial delay 10 seconds"]
    S --> B

    K -->|HTTP 401| T["Clear session if captured employee and token still match"]
    T --> U["Preserve pending Room records"]
    U --> V["Return Result.success and stop current worker"]
    T --> W["Session invalidation observed by MainActivity"]
    W --> X["Navigate to Login when active session becomes invalid"]
    X --> Y["Successful re-login schedules new sync work"]
    Y --> A

    K -->|Permanent non-retryable HTTP error| Z["Mark affected eligible records FAILED"]
    Z --> Q

    K -->|Invalid acknowledgement or unexpected exception| AA["Apply operation-specific failure handling"]
    AA --> AB{"Bounded retry permitted?"}
    AB -->|Yes| R
    AB -->|No| AC["Return Result.failure"]

    Q --> AD{"More eligible operations?"}
    AD -->|Yes| J
    AD -->|No| AE["Return Result.success"]
```

This diagram describes implemented synchronization behavior, not completed runtime verification. The four stages execute sequentially, with response handling applied during each stage. Photo deletion HTTP 404 is accepted as already deleted. Invalid or missing local photo files are marked FAILED without uploading. Cancellation propagates rather than being treated as successful completion. Recovery of FAILED records depends on DAO eligibility and subsequent scheduling; runtime demonstration remains outstanding.

## 3. Root Causes & Suspected Causes (Distinguished)
- **Confirmed Root Cause (Session Expiry)**: `SessionManager` managed session state imperatively without exposing reactive streams. `MainActivity` was unaware when `SyncWorker` cleared an invalid session on HTTP 401, leaving the user stranded on the protected task screen.
- **Suspected Cause (Mid-sync Interruption Delay)**: Accumulated exponential backoff delays during repeated interruption attempts, potentially causing WorkManager workers to enter prolonged backed-off states.

## 4. Impact
- Users experiencing token expiration were left on protected task screens without automatic redirection to login.
- Offline task/photo records remained safe in Room throughout all network and session failures.

## 5. Corrective Actions
- Exposed session validity via `StateFlow` (`SessionManager.isSessionValid`).
- Added lifecycle-aware session observation in `MainActivity` (`repeatOnLifecycle(Lifecycle.State.STARTED)`).
- Configured automatic navigation to `loginFragment` with protected back stack clearing (`popUpTo(R.id.nav_graph, inclusive = true)`).
- Ensured pending Room records remain intact and synchronize upon successful re-login.

## 6. Before/After Behavior
- **Before**: HTTP 401 cleared session data in background, but the UI stayed on the task list fragment.
- **After**: HTTP 401 triggers session invalidation emission, prompting `MainActivity` to immediately and cleanly navigate to Login and clear the protected back stack.

## 7. Regression Verification
- Expired active session -> Observed HTTP 401 -> Verified automatic redirection to Login.
- Re-logged in -> Verified pending data synchronized successfully.

## 8. Known Limitations
- MainActivity silently catches navigation exceptions without explicit logging.
- Physical server image cleanup is deferred.
- Low-severity Codex finding: In mock-server/server.js, if exclusive lock creation succeeds but writing the PID record fails, startup may leave a stale database lock. This remains a known limitation. Manual recovery requires verifying that no related server or reset process is running before removing the stale lock. No source-code fix has been applied.
- Valid sessions are restored using encrypted persistent storage.
- Outstanding verification: actual in-flight interruption recovery, automatic recovery after prolonged backoff, and FAILED-state monitoring demonstration.
- The earlier November 28 emulator captures were both Login-screen images and are not Dashboard/Task List evidence. Genuine Day 19 Dashboard (`03_dashboard.jpeg`) and task-list (`02_synced_tasks.jpeg`, `06_offline_tasks.png`) screenshots are now available under `doc/screenshots/day19/`; these later screenshots address that evidence gap.


## Documentation completion record

Governance and traceability: [AGENTS](../AGENTS.md), [requirements](REQUIREMENTS.md), [decisions](DECISIONS_LOG.md), [review history](CODEX_REVIEW.md).

Day 19 evidence was committed and pushed in 49ce2c9; corrected instructions and development plan were committed and pushed in d770195. Current documentation corrections remain pending submission. Later PR/merge status is unverified; a description draft is not evidence of a created PR.

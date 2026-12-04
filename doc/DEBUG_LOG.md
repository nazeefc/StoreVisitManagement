# StoreVisitManagement — Day 18 & 19 Debug Log

**Date**: November 27–28, 2026
**Branch**: `feature/day18-debug-monitor`

## Chronological Observations & Testing

1. **Network failure and recovery**
   - **Action**: Removed ADB reverse mapping while keeping wireless debugging connected. Created `Network Failure Test`.
   - **Expected**: Task saved locally with `PENDING` sync status and queued in WorkManager.
   - **Actual**: Task remained Pending in Room and UI while disconnected. Restoring ADB reverse mapping restored server reachability; WorkManager subsequently synchronized the task automatically.
   - **Result**: **PASS**.

2. **HTTP 500 observations — manual and automated evidence kept separate**
   - **Manual device observation (historical report)**: Network Inspector reportedly showed HTTP 500 followed by HTTP 200 for the mock-server failure simulation. The error response was “Simulated 500 server error for retry testing.” The failed request took 62 ms and the successful request took 39 ms. This is a historical manual observation; screenshot 14 is not its evidence.
   - **Automated API regression**: `node mock-server/test-api.js` Test 22 exercises the server's HTTP 500 response and subsequent successful API request ([14_api_test_results.png](screenshots/day19/14_api_test_results.png)). This is API-level evidence, not a WorkManager device retry test.
   - **Day 18 result**: The manual WorkManager recovery observation was reported as **PASS**; automated Test 22 independently passed.

3. **Server timeout**
   - **Action**: Suspended Node.js mock server process. Created `Day18 Timeout Test`.
   - **Expected**: Requests timeout after OkHttp/Retrofit timeout threshold (15s) without crashing app.
   - **Actual**: Network Inspector showed request durations of 15s 29ms, 15s 23ms, and 15s 18ms without HTTP response status. Task remained Pending during failure. Resumed server; task automatically synchronized.
   - **Result**: **PASS**.

4. **Expired session defect**
   - **Action**: Expired active test session in mock server database. Created `Day18 Session Expiry`.
   - **Expected**: Automatic redirection to Login upon receiving HTTP 401.
   - **Actual**: User remained on protected task screen despite session invalidation.
   - **Root Cause**: Session invalidation was not observable by `MainActivity`.
   - **Fix**: Added StateFlow-based session validity in `SessionManager`, lifecycle-aware session observation in `MainActivity`, and login navigation with protected back stack clearing ([10_session_expiry_recovery.png](screenshots/day19/10_session_expiry_recovery.png)).
   - **Regression Verification**: Expired a fresh session, observed HTTP 401 followed by automatic login redirection. Re-login successfully synchronized pending data.
   - **Result**: **FIXED AND VERIFIED**.

5. **Process kill and restart**
   - **Action**: Disconnected server connectivity, created `Day18 Restart Test` with a photo, force-stopped application using ADB, and reopened application.
   - **Expected**: Pending data remains available in Room and private storage.
   - **Actual**: Pending data remained available. Restored connectivity and observed successful synchronization ([09_database_sync_verified.png](screenshots/day19/09_database_sync_verified.png)).
   - **Result**: **PASS**.

6. **Day 18 mid-sync interruption — historical status**
   - **Action**: Verified a baseline HTTP 200 request, suspended the mock server, attempted interruption during synchronization, and disabled Wi-Fi.
   - **Expected**: Clean handling of an aborted upload.
   - **Actual**: Task remained Pending. Network Inspector detached; the initial health check timed out. After the server was resumed, the health check succeeded. The task remained Pending, possibly due to accumulated exponential backoff. Logout and re-login later completed manual recovery.
   - **Result**: **PARTIAL**. Actual interruption of an in-flight request was not conclusively verified.

7. **Day 19 recovery observation (separate from interruption test)**
   - **Action/observation**: After connectivity was restored and the user re-logged in, pending data synchronized successfully; the resulting Room/server state is shown in [09_database_sync_verified.png](screenshots/day19/09_database_sync_verified.png).
   - **Result**: **PASS (Recovery)** for recovery after connectivity/session restoration. This does not verify interruption during an active upload.

8. **Debugging Evidence**
   - Logcat showed WorkManager RETRY ([08_workmanager_retry.png](screenshots/day19/08_workmanager_retry.png)).
   - Background Task Inspector showed 7 retries and blocked queued workers.
   - Breakpoint inspection confirmed one pending task and one request item.
   - A suspend-all breakpoint resulted in an observed ANR during debugging; this was not established as an application defect.
   - Tools used: Logcat, Breakpoints, Network Inspector, Background Task Inspector, ADB, database inspection and PowerShell.

9. **Verification Summary**
   - Gradle build: Successful ([16_build_successful.png](screenshots/day19/16_build_successful.png)).
   - Unit tests: 10 passed, 0 failed ([13_jvm_unit_tests.png](screenshots/day19/13_jvm_unit_tests.png)).
   - Git diff check: Passed.
   - Codex verdict: PASS WITH MINOR OBSERVATION.
   - Only reported Day 18 observation: silently caught navigation exceptions.
   - Outstanding verification: Actual in-flight interruption, automatic recovery after prolonged backoff, failed-state monitoring demonstration.

---

## November 28, 2026 — Additional Verification

- Physical Android device connected and authorized.
- Debug APK (`app-debug.apk`, 9,694,746 bytes) and Release Unsigned APK (`app-release-unsigned.apk`, 4,384,561 bytes) successfully built in 32 seconds ([15_apk_files.png](screenshots/day19/15_apk_files.png), [16_build_successful.png](screenshots/day19/16_build_successful.png)).
- Gradle debug build and JVM test task completed successfully (10 passed: SyncRetryPolicyTest: 3, ExampleUnitTest: 1, TaskValidationTest: 6).
- Mock server API suite: 26 passed, 0 failed, 0 skipped ([14_api_test_results.png](screenshots/day19/14_api_test_results.png)).
- Mock server health endpoint responded successfully.
- All 16 genuine screenshots successfully captured, verified, hashed, and stored under `doc/screenshots/day19/`.
- Stress test store ID verified as `STR-003` (Apex Express Bay) for the 100 tasks and 50 photos.
- Duplicate record prevention verified via UUID match (`618da54d-4ab2-4b8f-9425-a6407ad148ce` in [12_server_uuid_verification.png](screenshots/day19/12_server_uuid_verification.png)).

---

## Day 19 — Manual Regression Testing & Final Verification Observations (November 28, 2026)

- **Physical Device Verification**: Verified physical device connectivity and operational flow.
- **Mock Server Regression Suite**: Executed `node mock-server/test-api.js` (26 passed, 0 failed, 0 skipped).
- **Gradle Build Verification**: Successfully executed `app:assembleDebug`, `app:assembleRelease`, and `app:testDebugUnitTest` (10 passed, 0 failed).
- **Genuine Screenshot Organization**: Organized and verified all 16 unique SHA-256 hashed screenshots under `doc/screenshots/day19/`.
- **Git Whitespace Check**: `git diff --check` passed with 0 errors.

Day 18 remains **PARTIAL**: the historical mid-sync test did not conclusively interrupt an in-flight request. Day 19 recovery after connectivity restoration and re-login is **PASS (Recovery)**, but is not evidence of in-flight interruption. Day 19 build, JVM/API results, and screenshot collection are recorded above; final signed-release verification remains outstanding.


## Documentation completion record

Governance and traceability: [AGENTS](../AGENTS.md), [requirements](REQUIREMENTS.md), [decisions](DECISIONS_LOG.md), [review history](CODEX_REVIEW.md).

Day 19 evidence was committed and pushed in 49ce2c9; corrected instructions and development plan were committed and pushed in d770195. Current documentation corrections remain pending submission. Later PR/merge status is unverified; a description draft is not evidence of a created PR.

Historical developer-confirmed installation on November 28, 2026: `adb install -r app/build/outputs/apk/debug/app-debug.apk` returned `Performing Streamed Install` and `Success`. The installed Debug APK was 9,694,746 bytes. Connectivity was subsequently restored and the developer confirmed the app worked. Current filesystem inspection finds no Debug APK at that path; this does not invalidate the historical installation. The unsigned Release APK remains present at `app/build/outputs/apk/release/app-release-unsigned.apk`, 4,384,561 bytes.

Connectivity restoration and re-login recovery are distinct observations. Day 18 remains historically PARTIAL; Day 19 is PASS (Recovery), without verified actual in-flight interruption. Manual device HTTP 500/200 recovery is separate from automated API Test 22. Duplicate evidence uses [client UUID](screenshots/day19/09_database_sync_verified.png) and [server UUID](screenshots/day19/12_server_uuid_verification.png), covering a sampled UUID and automated cases, not the full stress dataset. The workload was 100 tasks and 50 photos for STR-003; server totals 119/58 include previous records.

## UI Animation Enhancement — reported debugging and verification

- **RecyclerView crash:** The developer reported repeated IllegalArgumentException: Tmp detached view should be removed from RecyclerView before it can be recycled when task checkbox updates caused rebinds. The trace led to TaskListAdapter.resetAnimations() cancelling the item-root ViewPropertyAnimator while DefaultItemAnimator owned the root. The correction leaves root animation lifecycle to RecyclerView and limits custom removal motion to child content. Latest crash recurrence testing is not independently confirmed.
- **Task deletion vs. filtering:** Independent review found the custom task deletion transition also ran for filter-driven removals and the empty state could replace the final row too early. The correction marks the task ID only after a successful delete result, keeps the row while the request is pending, uses the default transition for unmarked removals, and waits for item animations before displaying the empty state.
- **Reduced motion:** Missing guards were added to store logout/retry and task back/add button interactions. The existing confetti remains 2,000 ms and removes itself after completion.
- **WorkManager timing:** During manual synchronization observations, upload did not begin immediately after connectivity returned; the developer observed delay while network constraints/backoff conditions applied. Synchronization later recovered after connectivity restoration and re-login. This does not mean WorkManager guarantees immediate execution.
- **Latest reported verification:** The developer reports manual testing complete and the latest Debug build successful in 44 seconds. APK installation after that build was not verified. Independent Codex re-review of the latest corrections is pending. No tests or build were run as part of this documentation update.

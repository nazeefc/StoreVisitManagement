# Independent Codex Review History

This record separates milestones and scope. It uses [README history](../README.md), [development history](DEVELOPMENT_PLAN.md), [debug log](DEBUG_LOG.md), [root-cause report](ROOT_CAUSE_REPORT.md), and the approved review instructions. Original full review transcripts are not all committed. Severity is recorded only where available; there is no combined project verdict or invented aggregate count.

## Day 16 — Tasks, photos and persistence

| Issue / component | Severity known | Correction / evidence | Status |
|---|---|---|---|
| Thumbnail lifecycle / adapters | Not recorded in available final record | Fragment viewLifecycleOwner passed explicitly; README bug report and manual thumbnail confirmation. | Corrected and manually observed. |
| Ownership, deletion consistency, orphan cleanup / repositories and DAOs | Earlier requests labeled safety concerns P0; final per-item severity not archived | Earlier review requests identified these concerns; development history records subsequent scope-limited review and manual CRUD observations. | Complete per-finding independent closure unavailable; do not invent closure. |
| Orphan files after failed cleanup; task list hidden after completion DB failure | Historical limitations | README records these limitations. | Accepted limitations, not newly fixed here. |

## Day 17 — Synchronization review

Historical verdict: **REVISION REQUIRED** before four approved corrections. A post-correction independent code re-review is not established by available records.

| Issue / component | Severity | Correction | Evidence and status |
|---|---|---|---|
| Room SQL text defaults mismatch / entities and MIGRATION_1_2 | Original severity not available | Align quoted defaults; regression test source added. | [AppDatabase](../app/src/main/java/com/example/storevisitmanagement/data/local/AppDatabase.kt), README correction history. Implementation recorded; no migration test execution/passing claim. |
| Child photos not tombstoned with task / server | Original severity not available | Actual server defines trg_server_task_tombstone_photos AFTER UPDATE OF is_deleted; WHEN NEW.is_deleted = 1 updates child rows within the same SQLite statement. | [server.js](../mock-server/server.js), historical API regression. Current source DOES use a SQLite trigger; contrary planning wording is not supported. |
| Conflicting equal timestamps / server sync | Original severity not available | Reject stale and conflicting equal timestamps; accept identical retries. | server.js and 26-test API result; separate Worker lost-ack test not performed. |
| Recoverable errors reported as success / SyncWorker | Original severity not available | Transient/permanent classification and bounded unexpected retries. | [SyncRetryPolicy](../app/src/main/java/com/example/storevisitmanagement/data/sync/SyncRetryPolicy.kt); 3 retry-policy JVM tests in final suite. |

## Day 18 — Session expiry and monitoring

Historical code-review verdict: **PASS WITH MINOR OBSERVATION**, scoped to session handling. This does not turn historical runtime monitoring **PARTIAL** into PASS.

| Issue / component | Severity | Correction / evidence | Status |
|---|---|---|---|
| 401 did not redirect protected UI | Not recorded here | SessionManager StateFlow and lifecycle-aware MainActivity navigation; debug log confirms redirect and re-login. | Fixed; manual observation recorded. |
| Silently caught navigation exception | Minor observation; exact severity not supplied | MainActivity behavior described in root-cause report. | Accepted limitation; no new source fix. |
| In-flight interruption/backoff/FAILED monitoring | Verification gap | Day 18 remains PARTIAL; later Day 19 PASS (Recovery) records restored connectivity/session recovery. | Actual in-flight interruption, prolonged-backoff recovery and FAILED demonstration remain unverified. |
| Server lock PID-write failure | Low in historical report | Lock may remain after exclusive creation if PID write fails. Manual recovery requires confirming no related process remains. | Documented limitation; no source correction. |

## Day 19 — Documentation and submission review

| Finding | Severity | Correction / evidence | Status |
|---|---|---|---|
| Historical evidence removed or misattributed | Not preserved per finding | Preserve Day 17 history and Day 18 PARTIAL; Day 19 screenshots are later illustrations. | Corrected documentation; original screenshots preserved. |
| Duplicate prevention overstated | Not preserved per finding | Limit claim to sampled client/server UUID plus automated idempotency cases. | Client screenshot 09 and server screenshot 12; no full stress-data audit. |
| Wrong screenshot/artifact references and submission status | Not preserved per finding | Debug installation historical; Release unsigned; committed Day 19 evidence distinguished from current work. | See CURRENT_STATUS and TEST_REPORT. |
| Manual 500 recovery confused with API Test 22 | Not preserved per finding | Separate physical WorkManager observation from automated server/API response test. | DEBUG_LOG retains both observations separately. |

## November 30 — Agent instructions and development plan

The approved review reported **3 High and 10 Medium findings**. The full original numbered review is not in the inspected repository; assigning each reconstructed issue to a particular severity would invent history. Commit d770195 contains the corrected baseline.

Documented correction subjects were unsupported readiness claims; exact toolchain; complete approval/review workflow; proportional verification; security/Git exclusions; retrospective provenance; setup/day history; opaque tokens; Android/server boundaries and diagrams; limited verification claims; historical APK installation; completed commits versus pending handoff; and relative evidence links/privacy. These thirteen subjects summarize the available correction instructions, not a fabricated original numbered severity mapping.

Resolution evidence: d770195 instructions and development plan; present [AGENTS](../AGENTS.md) preserves all 16 steps and technical baseline.

## Current documentation regressions and corrections

| Regression | Correction | Resolution status |
|---|---|---|
| AGENTS recreated from obsolete template | Restore exact d770195 baseline, add actual Gemini/Codex tooling and unconfirmed Cursor substitution acceptance; remove old agent.md after transfer. | Corrected in current documentation work. |
| REQUIREMENTS missing | Add IDs, acceptance criteria, day scope and implementation/evidence traceability. | [Requirements](REQUIREMENTS.md) created. |
| Five incomplete ADRs and quality guarantees | Expand to 18 decisions with rationale, trade-offs, source and verification. | [Decisions](DECISIONS_LOG.md) corrected. |
| Different review scopes combined under one verdict | Separate milestones; retain unavailable severity/closure explicitly. | This document corrected. |
| Claimed migration execution and mandatory Day 19 test work | Remove execution claims and out-of-scope pending test requirements. | No test execution inferred. |
| Stale submission/installation and wrong client UUID screenshot | Record d770195 completed; current changes pending; historical install success; client 09/server 12. | Existing documents corrected. |

No application fixes, tests, builds or independent runtime verification were performed during this documentation correction. Current documentation awaits developer-controlled submission. See [status](CURRENT_STATUS.md).

## UI Animation Enhancement — review findings and corrections

The prior independent review identified minor issues in the animation implementation:

| Finding | Correction recorded in source | Status |
|---|---|---|
| Task-specific shrink/slide was applied to any list removal, including filter changes. | Track pending task deletions, wait for the repository result, and mark a task ID for custom removal only after success. Unmarked task removals use the default ItemAnimator transition. | Correction implemented; latest independent re-review pending. |
| The last task's removal could be hidden when the empty-state container replaced the RecyclerView. | Keep the RecyclerView visible through item animation and defer the empty-state display until the ItemAnimator reports completion. | Correction implemented; runtime behavior not independently verified. |
| Some button press animations lacked reduced-motion guards. | Guard store logout/retry and task back/add interactions with ValueAnimator.areAnimatorsEnabled(). | Correction implemented; device-level reduced-motion regression test not reported. |
| Earlier root-animation cancellation caused a RecyclerView tmpDetached crash. | Leave item roots to DefaultItemAnimator; custom removal effects animate child content and cancel/reset only their own child animations. | Source correction present; no post-correction crash reproduction result claimed. |

The enhancement also retains the 2,000 ms full-screen confetti and login error styling. The developer reports manual testing complete and a latest Debug build successful in 44 seconds; installation after that build is unverified. This document records the findings and code corrections, not an independent final approval.

# StoreVisitManagement — Architecture Documentation

## 1. Architectural Overview
The application follows the recommended **MVVM (Model-View-ViewModel)** architectural pattern combined with the **Repository Pattern** and an **Offline-First** synchronization model.

- **UI Layer (`ui/`)**: Fragments and Activities observe lifecycle-aware `StateFlow` from ViewModels (`StoreListViewModel`, `TaskViewModel`, `AuthViewModel`), ensuring robust state preservation across configuration changes and lifecycle safety.
- **Data Layer (`data/`)**: Repositories abstract data sources, coordinating between remote REST services (`ApiClient`) and local Room storage (`AppDatabase`).
- **Offline-First Storage**: Room acts as the single source of truth for local task CRUD, store caching, and photo entity management. Captured JPEGs are stored in app-private storage (`filesDir/photos/`).
- **Background Synchronization**: WorkManager (`SyncWorker`) executes background uploads upon network reconnection (`NetworkType.CONNECTED`) with exponential backoff.
- **Secure Sessions**: Authentication tokens and employee sessions are securely encrypted using Android Keystore-backed `EncryptedSharedPreferences`.

---

## 2. Database ER Diagram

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

---

## 3. Synchronization Execution Flow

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

## 4. UI Animation Layer

Animation behavior is implemented in the existing Activities, Fragments, adapters, and a small custom ConfettiView; it does not add a business/data layer. View and RecyclerView animations are presentation-only.

- MainActivity, LoginFragment, StoreListFragment, and TaskListFragment provide screen entrances, field/error feedback, and button/dialog interactions.
- TaskListAdapter uses DefaultItemAnimator for item-root removal and movement. Its child-content animation is enabled for a task only after the successful deletion result; other task-list removals retain the neutral default transition. The empty-state panel is displayed after pending item animations complete.
- Nested photo removal uses a child-content shrink/fade effect. Adapter recycling/reset logic does not cancel RecyclerView-owned item-root animations.
- ConfettiView covers its parent, uses the measured overlay height for particle travel, and self-removes after 2,000 ms. Task completion events follow a successful local update and carry an action ID to suppress stale/duplicate celebrations.
- Custom motion checks ValueAnimator.areAnimatorsEnabled() where started. Navigation XML transitions and ordinary Android view animations remain platform-managed.

No Room schema, API, authentication, task repository, camera, or synchronization semantics are changed by the animation layer.

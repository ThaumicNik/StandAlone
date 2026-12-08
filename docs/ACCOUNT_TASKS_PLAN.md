# Implementation plan for account-based task assignment

**Goal.** An administrator can create accounts, assign and manage tasks in a browser, and see progress reported from Android. A mobile user can sign in to a configured server, work on assigned tasks offline after the first sync, and manage their profile and app settings.

## Proposed first release

| Area | Behavior |
| --- | --- |
| Admin web console | Sign in as an admin. Create, edit, assign, reassign, unassign, and delete tasks. List and filter tasks by assignee and status, including unassigned work. Show the current server-confirmed status and when it last changed. Create and disable user accounts, edit display names, and reset passwords. |
| Accounts and tasks | Each account has an immutable ID, a unique username, a role (`admin` or `member`), an active/disabled flag, a display name, and an optional photo. Each managed task has zero or one assignee, identified by account ID. The admin owns task details and assignment. Members can view their assigned tasks and update their status (`open`, `in_progress`, or `done`). |
| Android Profile | Use the existing Profile tab for username/password sign-in, viewing account information, editing the display name and photo, and signing out. Put a Settings gear in the top bar and move the existing server URL control there. Keep Settings reachable before sign-in. Surface saving, validation, connectivity, and session-expiry states. |

Use admin-created accounts and an admin-assisted password reset for the first release. Provision the first admin through server configuration or a setup command with no default credentials. Require a password change after initial provisioning or reset. Keep profile edits online with a retryable error when the connection drops. Task monitoring means tracking saved status and timestamps, including changes from mobile after sync. Live presence, push notifications, self-registration, and team assignments can follow separately.

## Current starting point

- `sync-server` serves the Java/Docker task API and a shared binary change feed. The demo has optional shared-token authentication. The task API accepts opaque payloads, and an `assignee` string in a payload carries no authorization. [Server README](../sync-server/README.md), [REST v1](REST.md)
- Android's Profile tab currently configures the endpoint. `SyncRepository` and `TaskViewModel` key the journal, cursor, status, and edit drafts by endpoint. The app already uses WorkManager and shows cached tasks in Tasks and Planner. [MainActivity](../app/src/main/java/com/edu/standalone/MainActivity.kt), [SyncRepository](../app/src/main/java/com/edu/standalone/SyncRepository.kt), [TaskViewModel](../app/src/main/java/com/edu/standalone/TaskViewModel.kt)
- `sync-core` uses stable operation IDs and whole-record SET/DEL. Add account rules in the task service and adapt the authenticated transport to the existing `RemoteStore` contract. Keep account, profile, and task-specific rules outside the reusable sync library. [Sync core](../sync-core/README.md), [Task editing](TASK_EDITING.md)

## Implementation sequence

### 1. Add the account and task service to `sync-server`

- Add managed mode with a versioned API and durable transactional storage. SQLite in the existing Docker volume is a proposed fit for a single server instance. Store accounts, sessions, profiles, tasks, change events, and operation acknowledgements. Commit task changes, their feed entries, and any operation acknowledgement together.
- Enforce account and role checks in every managed endpoint. Resolve the member identity from the authenticated session. Keep passwords in salted password hashes and use revocable sessions. Use secure, HTTP-only cookies and CSRF protection for the browser, expiring bearer credentials for Android, and HTTPS for remote deployments. Rate-limit sign-in attempts, revoke sessions when an account is disabled or its password is reset, and restrict first sign-in after provisioning or reset to password change. Keep passwords and session secrets out of logs and return session credentials only to the client establishing the session.
- Define the managed task schema around the existing title, address, schedule, and status. Add task ID, assignee ID, assignment version, record version, and update timestamps. Validate inputs server-side. Reject stale admin edits and prompt the admin to reload before retrying. On disabling a member, keep their tasks visible to admins with the assignee marked disabled so they can be reassigned.
- Document account, profile, avatar, admin-task, and member-sync contracts. Specify access-denied and expired-session responses, validation errors, task conflicts, cursor rules, and retries before connecting the clients.

### 2. Implement account-scoped task sync

- Provide an ordered, paginated feed for each account with its own cursor. Emit a complete task record when assigned or changed, and a removal event when deleted, unassigned, or reassigned away. Reassignment emits a removal for the old assignee and a full record for the new assignee in the same transaction. A new client starting at the initial cursor must be able to build its task list. When serving history, return only removal records for entries from revoked assignments, retaining their cursor positions so old task details remain inaccessible and pagination still advances.
- Translate a queued mobile status edit into a request carrying the task ID, requested status, assignment version, and stable operation ID. Apply the change to the current server record and publish that record through the feed. Accept only status changes for the current assignee and assignment version. This prevents a stale queued change from applying if a task moves from A to B and later back to A, while allowing an admin's title or schedule edit to survive a mobile status update. Within the same assignment, use server acceptance order for competing status updates in the first release.
- Scope deduplication to the authenticated account and preserve the original outcome on retries. Keep expired-session and transient failures pending. Report a stale assignment or deleted task as a final rejection, remove its pending overlay, and reconcile with the confirmed feed. A pending status change must never make a removed task visible again.

### 3. Build the admin console on the same server

- Serve a small browser console from `sync-server` under `/admin`. Provide sign-in, a task list and editor, and an account list and editor. Reuse the service's validated task and account operations for all browser actions so browser changes flow into Android sync.
- Include task search, assignee and status filters, an unassigned view, and confirmation for deletion. Show the last saved status and its timestamp. Reload the list after an action and provide manual refresh for updates that arrive from mobile. Cover empty lists, invalid forms, stale edits, and expired sessions.

### 4. Connect Android Profile, Settings, and assigned tasks

- Wire the Profile route to sign-in, password change, profile viewing and editing, and sign-out. Use the Android photo picker with a preview and removal action. Validate file type and size on upload, store the photo on the server, and show initials or a placeholder when none is set. Keep the existing Compose resources and account navigation.
- Scope cached tasks, credentials, sync work, pending operations, cursors, drafts, and sync status to the normalized endpoint plus immutable account ID. Include a server dataset identifier in the managed contract so a database reset at the same URL triggers a fresh sync. Protect stored credentials with Android Keystore-backed storage and exclude secrets and account stores from Android backup.
- Bind WorkManager jobs to their original account and session. On sign-out or account/server switch, hide that account's data and cancel its jobs. Guard against completions from a previous session updating the active UI or using another account's credentials. Retain unsent status edits in the original protected cache and resume them only after the same account signs back in. When credentials expire, prompt for sign-in and pause network sync without dropping the queue.
- Show assigned tasks in both Tasks and Planner. Keep cached tasks available offline for the active account and allow status updates with the existing pending indicator. Display the last successful sync time, since assignment changes become visible when the device reconnects. Hide create, edit-details, and delete actions in managed member mode and enforce those limits on the server.

### 5. Migrate and validate

- Keep the existing v1 demo and its personal-task workflow available in an explicit demo mode with separate storage. In managed mode, turn off the legacy shared task and sync routes. Leave old Android journals and pending demo work in their original store. For an existing server dataset, back up the volume and provide an explicit, repeatable import of live tasks into managed storage. Import them unassigned for an admin to review and assign. Start managed clients with fresh cursors.
- Add server integration coverage for authorization on every read and write path, assignment transitions, pagination, replay after restart, idempotent retry, concurrent edits, and migration. Exercise the console and Android against the same Docker backend. Record test results and update the server setup, API, and app validation docs as part of implementation.

## Acceptance criteria

1. An admin creates accounts A and B, creates a task, assigns it to A, and filters the console to find it by assignee and status. A sees it in Tasks and Planner after sync. B cannot see it through the app or the API. A member cannot access admin functions or change another account's profile.
2. A changes a task status offline and restarts the app. The status stays pending and reaches the console after reconnecting. Retrying after a lost response produces one logical change. A concurrent admin edit to title or schedule survives.
3. If an admin reassigns or deletes a task while A is offline, A removes it after sync and any obsolete queued change cannot restore or modify it. B receives a reassigned task. Replaying A's feed from the initial cursor after revocation reveals no removed task details. An old queued change is still rejected if the task was subsequently assigned back to A.
4. On the same device, signing out of A or switching to B hides A's tasks, profile, and drafts. B's sync cannot use A's credentials or queue. Signing back in as A resumes valid queued edits. Resetting a password or disabling an account invalidates its active server sessions.
5. A user can edit their display name, set or remove a photo, and reopen the app to see the saved profile. A failed save keeps the previous saved profile available and offers retry. The Profile gear opens Settings in both signed-in and signed-out states.
6. After a container restart, accounts, profiles, tasks, and assignment history needed by sync still work. Importing the same legacy dataset twice creates no duplicate tasks. Managed mode denies legacy shared access, and the explicit demo mode continues to support its existing workflow.

# Editing and deleting tasks

Open a task from the list or planner and select «Редактировать заявку» to change
its title, address or schedule. The same editor provides text input and date/time
pickers for new and existing tasks. The title must not be blank. Successful local
persistence returns to the task details; failed persistence leaves the draft open.

An edit keeps the existing task ID. Under the endpoint session's local lock, the
app reads the latest JSON and replaces only fields changed from the editor's
original snapshot. This preserves status, unknown server fields and untouched
address/time/title changes that arrived while editing. Saving a deleted task fails
instead of recreating it. The synchronization protocol still sends whole records;
this does not add cross-client conflict detection or field merging on the server.

Edit drafts have separate saved-state keys per endpoint and task. They survive
saved-state recreation and do not overwrite an unfinished new-task draft. Back
closes the editor and retains its draft; reopening that task resumes it. A
successful save clears that task's draft. Missing address/time fields are edited
as empty strings, without persisting localized display placeholders. These remain
Android saved-state drafts, not a durable draft database.

Select «Удалить заявку» and confirm the dialog to delete a task. Cancel makes no
change. A local DEL hides the task immediately and retains its operation for later
synchronization, including after restart. The view returns to the originating tab
only after successful local persistence. Storage errors remain visible. A rejected
deletion can restore the confirmed task during synchronization; full rejected-change
management remains separate work.

The details layout now scrolls and groups task information, status controls and
editing/deletion actions. Android Back returns from the editor to details and then
to the originating tab. Existing details previews use the updated layout, and a
new preview covers editing.

Regression coverage:

- `TaskEditsTest`: preserves latest status/unknown/untouched fields, refuses stale
  edits after deletion, and exercises edit/delete recovery and propagation through
  the in-memory sync server using a private file store.
- `TaskPersistenceTest`: restores edit state independently of a new-task draft.
- `TaskActionsScreenTest`: edit callback, delete confirmation and cancellation.

The tests use private fixtures and do not write to the configured backend. On
25 November 2026 the debug and instrumentation APKs built, and all seven host app
tests passed. New Android regression tests compiled but were not run; no device is
currently connected, and the preceding emulator attempt failed ADB authorization.
Visual and device acceptance remain open.

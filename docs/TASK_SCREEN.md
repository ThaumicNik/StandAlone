# TaskScreen design

Implemented from the connected Open Figma MCP document `Untitled`, page `Main`,
frame `16:543` (`TasksScreen`). The Android screen uses native Compose layout,
real cached task data, date groups, status variants, search and sync details.
The planner slot is disabled because the app has no planner implementation.
Creation remains available after the list. Detail/editor/profile content is unchanged.

Icons in `app/src/main/res/drawable-nodpi/figma_*.png` are direct transparent PNG
exports from the design: Search 7:117, Waypoint 10:45, Clocks 10:71,
Chevron 10:72, Tasks 16:448, Account 16:456, sync bars 4:53, error 5:102.
System status/navigation bars are provided by Android. Typography uses the app's
installed system font; the design names Inter for headings and Roboto for navigation.

Dates accept ISO dates or dd.MM.yyyy prefixes, plus Сегодня/Завтра labels.
Times without a recognizable date appear under Без даты.

Validation: TaskDayTest covers explicit/invalid/missing dates. TasksScreenTest runs
on the emulator and checks search, card navigation callbacks, pending indication
and sync details. LocalBackendSmokeTest is opt-in (`-e backendSmoke true`) and
synchronizes the configured demo endpoint into the app cache. Run it only against
a local backend containing test data. Normal instrumentation runs skip this test.

## Local verification on 20 November 2026

APK build and 3 JVM unit tests passed. Emulator instrumentation passed the
TaskScreen interaction test and the opt-in backend smoke test.
The host refused Docker's original port 8080 binding. The test backend was started
with `docker compose -f compose.yaml -f build/compose-ui-test.yaml up -d`, publishing
18080. The emulator host route 10.0.2.2 timed out; `adb reverse tcp:18080 tcp:18080`
and the app profile endpoint `http://127.0.0.1:18080` worked. Three test records
with IDs prefixed `ui-demo-` were added to the initially empty backend.
The original Compose configuration and default app endpoint remain in source.
Android WorkManager had an existing retry backoff; the direct smoke test verifies
transport and cached downloads, not the timing of background retries.

## Manual sync fix

Port 8080 is held by httpd.exe; Docker continues to use 18080.
Manual retries and endpoint changes now use a separate `sync-manual` WorkManager
request with REPLACE, so they do not sit behind background exponential backoff.
Background edit scheduling retains its existing follow-up queue. Both paths share
the existing sync lock and durable operation IDs.
The emulator regression test completed manual WorkManager sync successfully and
verified a fresh endpoint-specific lastSync timestamp; both backend smoke checks
passed (2 tests). The updated APK was installed on the emulator.
The adb reverse tunnel must be restored after an emulator/device restart.

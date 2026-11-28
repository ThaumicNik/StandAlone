# Planner

The planner is an original Compose layout that follows the task list's green,
white and rounded-card styling. It reuses task cards and cached repository data;
opening the agenda does not require a network request or a separate data store.

The week strip starts on Monday and shows task counts for each day. Select a day,
move between weeks, or return to today. The agenda sorts tasks by their starting
time, placing tasks without a clock time last. The active filter hides completed
tasks and updates the daily counts. The undated filter shows records without a
recognizable date. Empty agendas offer task creation. Opening a task and returning
preserves the selected date and filters; Android Back returns from details/editor
before leaving the current tab.

The task editor offers Android date and time dialogs alongside the existing text
field. Picker selections use `yyyy-MM-dd HH:mm` in the existing `time` property,
so the wire format and synchronization modules are unchanged. A date or time can
also be supplied independently, and the schedule can be cleared. The existing
draft persistence applies to these values.

The shared schedule parser supports ISO dates (including a `T` separator),
`dd.MM.yyyy`, and the legacy Russian Сегодня/Завтра labels. Invalid dates remain
undated. Time-only records stay undated. Legacy relative labels retain their
existing meaning relative to the current day; new picker values use absolute dates
to avoid moving a task to another day as time passes.

Verification covers schedule parsing and picker serialization in
`TaskScheduleTest`, existing list grouping in `TaskDayTest`, and agenda filters,
task callbacks and tab selection in `PlannerScreenTest`. The screen includes a
populated Compose preview without backend access.

Validation on 25 November 2026: debug APK and instrumentation APK builds passed;
all seven app JVM tests passed. Two existing test files needed missing JUnit
imports to compile. The Pixel 9 emulator started, but ADB reported `unauthorized`
even after restarting the task's ADB server. Device interaction tests and visual
inspection therefore remain unverified. The headless test emulator was closed.

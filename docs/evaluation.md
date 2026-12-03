# Room vs. RoomKit evaluation protocol

Status: planned experiment; no results collected.

Compare two Android projects with identical Room 3 version, Kotlin/KSP/AGP versions, schema, UI requirements and acceptance tests. The only intended treatment difference is native Room DAO SQL versus RoomKit annotations where supported. Use a verified available RoomKit artifact or a fixed local build. Record commit, artifact hash, model/version, prompt, settings and date. Start independent fresh sessions, alternate arm order and run at least five paired trials; retain failures.

## Shared task

Build a journal data layer with auto-generated Long id, caption and nullable note; and a membership table with composite (user_id, group_id) key. Implement insert, observe all sorted by id descending, nullable lookup, bulk lookup, caption filter, caption AND minimum id OR null note, count, existence, stable paginated caption filter, delete by key, bulk delete, conditional delete and composite lookup/delete. Include a native projection query. Use persistent and in-memory databases. No extra driver requirement.

Arm A uses native Room. Arm B uses RoomKit for supported operations and native Room otherwise. Supply each arm equivalent relevant documentation and the same task, test harness and time/token budget. Do not reveal expected SQL to only one arm.

## Acceptance tests

Use identical seed data and assertions: empty results, missing key, mapped columns, composite key order, AND/OR grouping, null predicates, empty IN and NOT_IN semantics, stable pages, affected rows, Flow update after committed write, persistent close/reopen and native projection. Test destructive operations in isolated databases. Verify compilation with real Room KSP and execute instrumentation tests on the same emulator configuration.

## Measurements

Record initial build success, final build and test success, number of compiler-failure attempts, correction turns, elapsed time, handwritten DAO nonblank/noncomment lines, handwritten SQL statements, total changed source lines, and reviewer findings. Exclude generated code from handwritten counts; report generated size separately if desired. Count one failed build invocation as one failure, not each diagnostic. Stop at the same predefined budget (e.g. five correction turns) and record unfinished trials rather than dropping them.

For maintainability, apply the same follow-up change: rename a Kotlin property while retaining its mapped column and add a second sort criterion. Measure changed lines, corrections and test results. Have a reviewer use the same rubric for correctness, readability and schema preservation; blind arm labels where practical.

| Trial | Arm | Initial build | Final tests passed/total | Failed builds | Correction turns | DAO lines | SQL statements | Seconds | Findings |
|---|---|---|---|---|---|---|---|---|---|
| 1 | A | — | — | — | — | — | — | — | — |
| 1 | B | — | — | — | — | — | — | — | — |

Report paired differences, medians and ranges, pass rates and all failures. Do not infer runtime speed from source size or compilation success. Small samples and model variability limit generalization.

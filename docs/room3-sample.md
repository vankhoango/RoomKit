# Phase 5.7.6 — Sample application

The sample owns one lazy persistent database per application process. MainActivity uses only public RoomKit APIs, inserts on explicit button clicks, reads the inserted row, and observes ordered entries. Activity destruction cancels lifecycleScope work without closing the shared database. No automatic insert on recreation.

Manual smoke test: launch, add an entry, rotate, confirm no extra entry, add another, force stop and relaunch, confirm both persist. Use a fresh install if an older sample schema prevents opening; do not clear real user data.

The application test checks instance reuse only; UI and persistence smoke checks are manual. Existing factory tests cover persistence separately. No schema or dependency changes.

# SQLite driver configuration (Room 3)

RoomKit delegates default driver selection to Room. Neither generated factory sets a driver, and neither RoomKit artifact declares a SQLite dependency. The optional builder callback is invoked once before building.

```kotlin
val database = buildAppDatabase(AppDatabase::class, context, "app.db")
```

Applications may explicitly configure a driver through the callback. If an application chooses BundledSQLiteDriver, it must arrange the corresponding AndroidX SQLite dependency itself. RoomKit does not require it. Room's own transitive dependencies are unaffected.

SQLite capabilities depend on the selected driver and Android version. Validate existing database files and migrations before changing drivers in a shipped application.

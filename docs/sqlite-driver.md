# SQLite Driver Configuration

RoomKit delegates default SQLite driver selection to AndroidX Room.

Generated persistent and in-memory database factories do not install a specific SQLite driver or introduce additional SQLite dependencies.

Applications can use Room's default driver behavior without additional configuration.

Developers can explicitly configure their preferred SQLite driver through the database builder configuration callback, following standard Room configuration practices.

RoomKit preserves Room's database configuration, schema export and migration behavior.
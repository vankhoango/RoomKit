package net.khoango.roomkit.sample.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [JournalEntryEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class SampleDatabase : RoomDatabase() {
    // Internal integration detail for this prototype; see README for the planned public API.
    abstract fun journalEntries(): JournalEntryDao_RoomKit
}

package net.khoango.roomkit.sample.data

import net.khoango.roomkit.RoomKitDatabase
import androidx.room.RoomDatabase

@RoomKitDatabase(
    entities = [JournalEntryEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class SampleDatabase : RoomDatabase() {
    abstract fun journalEntries(): JournalEntryDao
}

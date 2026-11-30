
package net.khoango.roomkit.sample.data

import androidx.room.RoomDatabase
import net.khoango.roomkit.RoomKitDatabase

@RoomKitDatabase(
    entities = [JournalEntryEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class SampleDatabase : RoomDatabase() {

    abstract fun journalEntries(): JournalEntryDao
}

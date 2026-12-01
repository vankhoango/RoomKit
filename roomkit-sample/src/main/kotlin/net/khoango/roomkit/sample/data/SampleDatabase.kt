package net.khoango.roomkit.sample.data

import net.khoango.roomkit.RoomKitDatabase
import androidx.room.RoomDatabase

@RoomKitDatabase(
    entities = [JournalEntryEntity::class, MembershipEntity::class],
    version = 3,
    exportSchema = true,
)
abstract class SampleDatabase : RoomDatabase() {
    abstract fun memberships(): MembershipDao
    abstract fun journalEntries(): JournalEntryDao
}

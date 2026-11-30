package net.khoango.roomkit.sample.data

import androidx.room.Insert
import androidx.room.OnConflictStrategy
import kotlinx.coroutines.flow.Flow
import net.khoango.roomkit.RoomKitDao
import net.khoango.roomkit.SelectAll

/**
 * RoomKit adds only the convenience query annotation.
 * Standard Room annotations remain standard Room annotations.
 */
@RoomKitDao
interface JournalEntryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: JournalEntryEntity): Long

    @SelectAll
    fun observeAll(): Flow<List<JournalEntryEntity>>

    @SelectAll(orderBy = "id")
    fun observeAllAscending(): Flow<List<JournalEntryEntity>>

    @SelectAll(orderBy = "id", descending = true)
    fun observeAllDescending(): Flow<List<JournalEntryEntity>>

    @SelectAll(orderBy = "id", descending = true, limit = 5)
    fun observeLatestFive(): Flow<List<JournalEntryEntity>>

    @SelectAll(limit = 3)
    fun observeLimited(): Flow<List<JournalEntryEntity>>

    @SelectAll(limit = 0)
    fun observeEmpty(): Flow<List<JournalEntryEntity>>
}

package net.khoango.roomkit.sample.data

import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import kotlinx.coroutines.flow.Flow
import net.khoango.roomkit.Count
import net.khoango.roomkit.DeleteAll
import net.khoango.roomkit.DeleteWhere
import net.khoango.roomkit.DeleteById
import net.khoango.roomkit.DeleteByIds
import net.khoango.roomkit.Exists
import net.khoango.roomkit.RoomKitDao
import net.khoango.roomkit.SelectOne
import net.khoango.roomkit.SortCondition
import net.khoango.roomkit.SelectAll
import net.khoango.roomkit.SelectById
import net.khoango.roomkit.SelectByIds
import net.khoango.roomkit.SelectWhere
import net.khoango.roomkit.WhereOperator
import net.khoango.roomkit.WhereCondition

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
    @SelectById
    suspend fun findById(id: Long): JournalEntryEntity?

    @SelectById
    fun observeById(id: Long): Flow<JournalEntryEntity?>

    @SelectById
    suspend fun findEntry(entryId: Long): JournalEntryEntity?
    @SelectWhere("caption")
    fun observeByCaption(caption: String): Flow<List<JournalEntryEntity>>

    @SelectWhere("id", operator = WhereOperator.GREATER_THAN, orderBy = "id")
    suspend fun findAfter(id: Long): List<JournalEntryEntity>

    @SelectWhere("caption", operator = WhereOperator.LIKE, orderBy = "id", descending = true, limit = 5)
    fun searchRecent(pattern: String): Flow<List<JournalEntryEntity>>

    @SelectWhere("id", operator = WhereOperator.GREATER_THAN_OR_EQUAL,
        and = [WhereCondition("id", WhereOperator.LESS_THAN_OR_EQUAL)], orderBy = "id")
    suspend fun findRange(min: Long, max: Long): List<JournalEntryEntity>
    @Count(entity = JournalEntryEntity::class)
    suspend fun countAll(): Long

    @Count(entity = JournalEntryEntity::class)
    fun observeCount(): Flow<Long>

    @Count(entity = JournalEntryEntity::class, property = "caption")
    suspend fun countByCaption(caption: String): Long

    @Count(entity = JournalEntryEntity::class, property = "id",
        operator = WhereOperator.GREATER_THAN_OR_EQUAL,
        and = [WhereCondition("id", WhereOperator.LESS_THAN_OR_EQUAL)])
    suspend fun countRange(min: Long, max: Long): Long

    @Exists(entity = JournalEntryEntity::class)
    suspend fun hasEntries(): Boolean

    @Exists(entity = JournalEntryEntity::class, property = "id")
    suspend fun existsById(id: Long): Boolean

    @Exists(entity = JournalEntryEntity::class, property = "caption")
    fun observeExistsByCaption(caption: String): Flow<Boolean>

    @Exists(
        entity = JournalEntryEntity::class,
        property = "id",
        operator = WhereOperator.GREATER_THAN_OR_EQUAL,
        and = [WhereCondition("id", WhereOperator.LESS_THAN_OR_EQUAL)],
    )
    suspend fun existsInRange(min: Long, max: Long): Boolean

    @DeleteAll(entity = JournalEntryEntity::class)
    suspend fun deleteAll(): Int

    @DeleteAll(entity = JournalEntryEntity::class)
    suspend fun clear()
    @DeleteById(entity = JournalEntryEntity::class)
    suspend fun deleteById(id: Long): Int

    @DeleteById(entity = JournalEntryEntity::class)
    suspend fun removeEntry(entryId: Long)
    @DeleteWhere(entity = JournalEntryEntity::class, property = "caption")
    suspend fun deleteByCaption(caption: String): Int

    @DeleteWhere(entity = JournalEntryEntity::class, property = "id", operator = WhereOperator.LESS_THAN)
    suspend fun deleteBefore(id: Long): Int

    @DeleteWhere(entity = JournalEntryEntity::class, property = "id",
        operator = WhereOperator.GREATER_THAN_OR_EQUAL,
        and = [WhereCondition("id", WhereOperator.LESS_THAN_OR_EQUAL)])
    suspend fun deleteRange(min: Long, max: Long): Int

    @DeleteWhere(entity = JournalEntryEntity::class, property = "caption", operator = WhereOperator.LIKE)
    suspend fun deleteMatching(pattern: String)
    @SelectOne(orderBy = "id", descending = true)
    suspend fun findLatest(): JournalEntryEntity?

    @SelectOne(property = "caption", orderBy = "id")
    suspend fun findByCaption(caption: String): JournalEntryEntity?

    @SelectOne(property = "caption", orderBy = "id", descending = true)
    fun observeLatestByCaption(caption: String): Flow<JournalEntryEntity?>
    @SelectByIds
    suspend fun findByIds(ids: List<Long>): List<JournalEntryEntity>

    @SelectByIds
    fun observeByIds(ids: Set<Long>): Flow<List<JournalEntryEntity>>

    @SelectByIds
    suspend fun findByCollection(ids: Collection<Long>): List<JournalEntryEntity>
    @DeleteByIds(entity = JournalEntryEntity::class)
    suspend fun deleteByIds(ids: List<Long>): Int

    @DeleteByIds(entity = JournalEntryEntity::class)
    suspend fun removeEntries(ids: Set<Long>)

    @DeleteByIds(entity = JournalEntryEntity::class)
    suspend fun deleteByCollection(ids: Collection<Long>): Int

    @SelectWhere("caption", operator = WhereOperator.IN)
    suspend fun findByCaptions(captions: List<String>): List<JournalEntryEntity>

    @SelectWhere("id", operator = WhereOperator.NOT_IN)
    fun observeExcept(ids: Set<Long>): Flow<List<JournalEntryEntity>>

    @SelectWhere("caption", operator = WhereOperator.IN,
        and = [WhereCondition("id", WhereOperator.GREATER_THAN)])
    suspend fun findMatching(captions: List<String>, minId: Long): List<JournalEntryEntity>

    @SelectOne(property = "id", operator = WhereOperator.IN, orderBy = "id", descending = true)
    suspend fun latestAmong(ids: Collection<Long>): JournalEntryEntity?

    @Count(entity = JournalEntryEntity::class, property = "id", operator = WhereOperator.NOT_IN)
    suspend fun countExcept(ids: List<Long>): Long

    @Exists(entity = JournalEntryEntity::class, property = "id", operator = WhereOperator.IN)
    suspend fun existsAmong(ids: List<Long>): Boolean

    @DeleteWhere(entity = JournalEntryEntity::class, property = "caption", operator = WhereOperator.IN)
    suspend fun deleteByCaptions(captions: List<String>): Int

    /** An empty exclusion list deletes every row. */
    @DeleteWhere(entity = JournalEntryEntity::class, property = "id", operator = WhereOperator.NOT_IN)
    suspend fun deleteExcept(ids: List<Long>): Int

    @SelectWhere("note", operator = WhereOperator.IS_NULL)
    suspend fun findWithoutNote(): List<JournalEntryEntity>

    @SelectWhere("note", operator = WhereOperator.IS_NOT_NULL)
    fun observeWithNote(): Flow<List<JournalEntryEntity>>

    @SelectWhere("id", operator = WhereOperator.GREATER_THAN,
        and = [WhereCondition("note", WhereOperator.IS_NULL), WhereCondition("caption", WhereOperator.IN)])
    suspend fun findWithoutNoteAfter(minId: Long, captions: List<String>): List<JournalEntryEntity>

    @SelectOne(property = "note", operator = WhereOperator.IS_NOT_NULL, orderBy = "id", descending = true)
    suspend fun latestWithNote(): JournalEntryEntity?

    @Count(entity = JournalEntryEntity::class, property = "note", operator = WhereOperator.IS_NULL)
    suspend fun countWithoutNote(): Long

    @Exists(entity = JournalEntryEntity::class, property = "note", operator = WhereOperator.IS_NOT_NULL)
    suspend fun hasNotes(): Boolean

    @DeleteWhere(entity = JournalEntryEntity::class, property = "note", operator = WhereOperator.IS_NOT_NULL)
    suspend fun deleteWithNote(): Int

    @SelectWhere("caption", or = [WhereCondition("note", WhereOperator.IS_NULL)])
    suspend fun findCaptionOrNoNote(caption: String): List<JournalEntryEntity>

    @SelectWhere("caption", and = [WhereCondition("id", WhereOperator.GREATER_THAN)],
        or = [WhereCondition("note", WhereOperator.IS_NULL), WhereCondition("id", WhereOperator.IN)])
    fun observeAlternatives(caption: String, minId: Long, ids: List<Long>): Flow<List<JournalEntryEntity>>

    @SelectOne(property = "caption", or = [WhereCondition("note", WhereOperator.IS_NULL)], orderBy = "id", descending = true)
    suspend fun latestAlternative(caption: String): JournalEntryEntity?

    @Count(entity = JournalEntryEntity::class, property = "caption", or = [WhereCondition("note", WhereOperator.IS_NULL)])
    suspend fun countAlternatives(caption: String): Long

    @Exists(entity = JournalEntryEntity::class, property = "caption", or = [WhereCondition("note", WhereOperator.IS_NULL)])
    suspend fun hasAlternative(caption: String): Boolean

    @DeleteWhere(entity = JournalEntryEntity::class, property = "caption", and = [WhereCondition("id", WhereOperator.GREATER_THAN)],
        or = [WhereCondition("note", WhereOperator.IS_NULL)])
    suspend fun deleteAlternatives(caption: String, minId: Long): Int
    @SelectAll(sort = [SortCondition("caption"), SortCondition("id", true)])
    fun observeMultiSorted(): Flow<List<JournalEntryEntity>>

    @SelectWhere("note", operator = WhereOperator.IS_NOT_NULL, sort = [SortCondition("caption"), SortCondition("id", true)])
    suspend fun findMultiSorted(): List<JournalEntryEntity>

    @SelectOne(sort = [SortCondition("caption"), SortCondition("id", true)])
    suspend fun firstMultiSorted(): JournalEntryEntity?
    @SelectAll(orderBy = "id", limit = 2, offset = 2)
    suspend fun staticPage(): List<JournalEntryEntity>

    @SelectAll(orderBy = "id", paginated = true)
    fun observePage(limit: Int, offset: Int): Flow<List<JournalEntryEntity>>

    @SelectWhere("caption", orderBy = "id", paginated = true)
    suspend fun captionPage(caption: String, limit: Int, offset: Int): List<JournalEntryEntity>
    @SelectWhere("caption", operator = WhereOperator.IN,
        and = [WhereCondition("note", WhereOperator.IS_NULL)],
        or = [WhereCondition("id", WhereOperator.GREATER_THAN)],
        sort = [SortCondition("caption"), SortCondition("id", true)], paginated = true)
    suspend fun regressionPage(captions: List<String>, min: Long, size: Int, skip: Int): List<JournalEntryEntity>
}

package net.khoango.roomkit.sample.data

import androidx.room3.Insert
import kotlinx.coroutines.flow.Flow
import net.khoango.roomkit.*

@RoomKitDao
interface MembershipDao {
    @Insert suspend fun insert(entry: MembershipEntity)
    @SelectById suspend fun find(userId: Long, groupId: String): MembershipEntity?
    @SelectById fun observe(userId: Long, groupId: String): Flow<MembershipEntity?>
    @DeleteById(entity = MembershipEntity::class) suspend fun remove(userId: Long, groupId: String): Int
    @DeleteById(entity = MembershipEntity::class) suspend fun clear(userId: Long, groupId: String)
}

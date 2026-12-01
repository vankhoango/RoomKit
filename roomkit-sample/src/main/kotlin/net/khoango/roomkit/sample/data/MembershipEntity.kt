package net.khoango.roomkit.sample.data

import androidx.room.Entity
import androidx.room.ColumnInfo

@Entity(tableName = "memberships", primaryKeys = ["user_id", "group_id"])
data class MembershipEntity(
    @ColumnInfo(name = "user_id") val userId: Long,
    @ColumnInfo(name = "group_id") val groupId: String,
    val role: String,
)

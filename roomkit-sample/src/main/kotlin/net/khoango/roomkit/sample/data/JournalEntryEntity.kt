package net.khoango.roomkit.sample.data

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val caption: String,
    val note: String? = null,
)

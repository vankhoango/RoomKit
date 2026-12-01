package net.khoango.roomkit.sample.data

import android.content.Context
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Room3MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val migration = object : Migration(2, 3) {
        override suspend fun migrate(connection: SQLiteConnection) {
            connection.prepare("CREATE TABLE IF NOT EXISTS `memberships` (`user_id` INTEGER NOT NULL, `group_id` TEXT NOT NULL, `role` TEXT NOT NULL, PRIMARY KEY(`user_id`, `group_id`))").use { statement ->
                statement.step()
            }
        }
    }

    // A synthetic v2 file: the nullable note exists, memberships does not.
    private fun seed(name: String) {
        val db = context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null)
        try {
            db.execSQL("CREATE TABLE `journal_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `caption` TEXT NOT NULL, `note` TEXT)")
            db.execSQL("INSERT INTO journal_entries (id, caption, note) VALUES (7, 'preserved', 'old note')")
            db.version = 2
        } finally { db.close() }
    }

    @Test fun migratesAndReopensWithoutDataLoss() = runBlocking {
        val name = "migration-${java.util.UUID.randomUUID()}.db"
        try {
            seed(name)
            val db = buildAppDatabase(SampleDatabase::class, context, name) { addMigrations(migration) }
            try {
                assertEquals(JournalEntryEntity(7, "preserved", "old note"), db.journalEntryDao().findById(7))
                val entry = MembershipEntity(9, "A", "owner")
                db.membershipDao().insert(entry)
                assertEquals(entry, db.membershipDao().find(9, "A"))
            } finally { db.close() }
            val reopened = buildAppDatabase(SampleDatabase::class, context, name)
            try {
                assertEquals("preserved", reopened.journalEntryDao().findById(7)?.caption)
                assertEquals("owner", reopened.membershipDao().find(9, "A")?.role)
            } finally { reopened.close() }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun missingMigrationFailsWithoutDestroyingData() = runBlocking {
        val name = "missing-migration-${java.util.UUID.randomUUID()}.db"
        try {
            seed(name)
            val db = buildAppDatabase(SampleDatabase::class, context, name)
            try {
                try {
                    db.journalEntryDao().findById(7)
                    fail("Expected a missing migration failure")
                } catch (expected: IllegalStateException) {
                    assertTrue(expected.message.orEmpty().contains("migration", ignoreCase = true))
                }
            } finally { db.close() }
            val recovered = buildAppDatabase(SampleDatabase::class, context, name) { addMigrations(migration) }
            try {
                assertEquals("old note", recovered.journalEntryDao().findById(7)?.note)
            } finally { recovered.close() }
        } finally { context.deleteDatabase(name) }
    }
}

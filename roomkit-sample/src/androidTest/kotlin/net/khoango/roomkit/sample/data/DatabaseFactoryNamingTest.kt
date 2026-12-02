package net.khoango.roomkit.sample.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseFactoryNamingTest {
    @Test fun typedFactoryAndAccessors() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var configured = false
        val configure: RoomDatabase.Builder<SampleDatabase>.() -> Unit = { configured = true }
        val database: SampleDatabase = buildInMemoryAppDatabase(SampleDatabase::class, context, configure)
        try {
            assertTrue(configured)
            assertNotNull(database.journalEntryDao())
            assertNotNull(database.membershipDao())
        } finally {
            database.close()
        }
    }
    @Test fun defaultDriverExecutesQueries() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = buildInMemoryAppDatabase(SampleDatabase::class, context)
        try {
            val dao = database.membershipDao()
            val entry = MembershipEntity(1L, "A", "owner")
            dao.insert(entry)
            assertEquals(entry, dao.find(1L, "A"))
        } finally {
            database.close()
        }
    }

    @Test fun explicitDriverExecutesQueries() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = buildInMemoryAppDatabase(SampleDatabase::class, context) {
            setDriver(AndroidSQLiteDriver())
        }
        try {
            val dao = database.membershipDao()
            val entry = MembershipEntity(2L, "B", "member")
            dao.insert(entry)
            assertEquals(entry, dao.find(2L, "B"))
        } finally {
            database.close()
        }
    }
    @Test fun persistentFactoryReopensDatabase() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "roomkit-factory-${java.util.UUID.randomUUID()}.db"
        val entry = MembershipEntity(3L, "C", "owner")
        var configured = 0
        try {
            val first: SampleDatabase = buildAppDatabase(SampleDatabase::class, context, name) {
                configured++
            }
            try {
                assertEquals(1, configured)
                first.membershipDao().insert(entry)
            } finally {
                first.close()
            }
            val second = buildAppDatabase(SampleDatabase::class, context, name) {
                configured++
            }
            try {
                assertEquals(2, configured)
                assertEquals(entry, second.membershipDao().find(3L, "C"))
            } finally {
                second.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test fun inMemoryFactoryInvokesConfigurationOnce() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var configured = 0
        val configure: RoomDatabase.Builder<SampleDatabase>.() -> Unit = {
            configured++
            setDriver(AndroidSQLiteDriver())
        }
        val database = buildInMemoryAppDatabase(SampleDatabase::class, context, configure)
        try {
            assertEquals(1, configured)
            val entry = MembershipEntity(4L, "D", "member")
            database.membershipDao().insert(entry)
            assertEquals(entry, database.membershipDao().find(4L, "D"))
            assertEquals(1, configured)
        } finally {
            database.close()
        }
    }
}

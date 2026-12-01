package net.khoango.roomkit.sample.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CompositeKeyTest {
    private lateinit var database: SampleDatabase
    private lateinit var dao: MembershipDao

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = buildInMemoryAppDatabase(SampleDatabase::class, context)
        dao = database.membershipDao()
    }

    @After
    fun closeDatabase() {
        if (::database.isInitialized) database.close()
    }

    private suspend fun seed() {
        dao.insert(MembershipEntity(1L, "A", "owner"))
        dao.insert(MembershipEntity(1L, "B", "member"))
        dao.insert(MembershipEntity(2L, "A", "member"))
    }
    @Test fun select() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals("owner", dao.find(1L, "A")?.role)
        assertEquals("member", dao.find(1L, "B")?.role)
        assertEquals(null, dao.find(2L, "B"))
    } }
    @Test fun reactive() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals("owner", dao.observe(1L, "A").first()?.role)
        dao.remove(1L, "A")
        assertEquals(null, dao.observe(1L, "A").first())
    } }
    @Test fun deletion() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(1, dao.remove(1L, "A"))
        assertEquals(0, dao.remove(1L, "A"))
        assertEquals("member", dao.find(1L, "B")?.role)
        assertEquals("member", dao.find(2L, "A")?.role)
        dao.clear(1L, "B")
        assertEquals(null, dao.find(1L, "B"))
        assertEquals("member", dao.find(2L, "A")?.role)
    } }
}

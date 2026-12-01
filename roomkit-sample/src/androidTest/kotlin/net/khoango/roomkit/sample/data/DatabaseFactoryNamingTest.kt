package net.khoango.roomkit.sample.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.room.RoomDatabase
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
}

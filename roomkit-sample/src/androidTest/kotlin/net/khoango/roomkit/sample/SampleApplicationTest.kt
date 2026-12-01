package net.khoango.roomkit.sample

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SampleApplicationTest {
    @Test fun applicationReusesDatabaseInstance() {
        val app = ApplicationProvider.getApplicationContext<SampleApplication>()
        assertSame(app.database, app.database)
        // The process owns this database; do not close it from the test.
    }
}

package net.khoango.roomkit.sample

import android.app.Application
import net.khoango.roomkit.sample.data.SampleDatabase
import net.khoango.roomkit.sample.data.buildAppDatabase

/** One database per application process; activities do not own or close it. */
class SampleApplication : Application() {
    val database: SampleDatabase by lazy {
        buildAppDatabase(SampleDatabase::class, applicationContext, "roomkit-sample.db")
    }
}

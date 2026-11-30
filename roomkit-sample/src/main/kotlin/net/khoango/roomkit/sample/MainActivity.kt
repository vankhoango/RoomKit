package net.khoango.roomkit.sample

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.khoango.roomkit.sample.data.JournalEntryEntity
import net.khoango.roomkit.sample.data.SampleDatabase
import net.khoango.roomkit.sample.data.buildSampleDatabase
/**
 * Demonstrates standard Room @Insert and RoomKit @SelectAll on one DAO.
 */
class MainActivity : AppCompatActivity() {
    private lateinit var database: SampleDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val output = TextView(this).apply {
            text = "RoomKit sample — loading journal entries…"
            textSize = 18f
            setPadding(32, 48, 32, 32)
        }
        setContentView(output)


        val database = buildSampleDatabase(
            applicationContext,
            "roomkit-sample.db",
        )

        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                database.journalEntries().insert(
                    JournalEntryEntity(caption = "Hello from RoomKit"),
                )
            }

            database.journalEntries().observeAll().collect { entries ->
                output.text = buildString {
                    appendLine("RoomKit — Journal entries")
                    appendLine()
                    entries.forEach { entry ->
                        appendLine("#${entry.id}: ${entry.caption}")
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        if (::database.isInitialized) database.close()
        super.onDestroy()
    }
}

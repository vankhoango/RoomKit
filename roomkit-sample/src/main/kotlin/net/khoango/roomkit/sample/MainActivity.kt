package net.khoango.roomkit.sample

import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import net.khoango.roomkit.sample.data.JournalEntryEntity

/** Demonstrates standard Room inserts and RoomKit reactive queries. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = (application as SampleApplication).database
        val dao = database.journalEntryDao()
        val output = TextView(this).apply { text = "Loading journal entries…"; textSize = 18f }
        val status = TextView(this)
        val add = Button(this).apply { text = "Add journal entry" }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
            addView(add)
            addView(status)
            addView(output)
        })
        add.setOnClickListener {
            add.isEnabled = false
            lifecycleScope.launch {
                try {
                    val id = dao.insert(JournalEntryEntity(caption = "Hello from RoomKit"))
                    val entry = dao.findById(id)
                    status.text = "Inserted #${entry?.id ?: id}"
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    status.text = "Insert failed: ${e.message}"
                } finally {
                    add.isEnabled = true
                }
            }
        }
        lifecycleScope.launch {
            try {
                dao.observeAllAscending().collect { entries ->
                    output.text = buildString {
                        appendLine("RoomKit — Journal entries (${entries.size})")
                        entries.forEach { appendLine("#${it.id}: ${it.caption}") }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                output.text = "Query failed: ${e.message}"
            }
        }
    }
}

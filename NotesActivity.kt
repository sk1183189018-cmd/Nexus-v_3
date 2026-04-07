package com.nexus.assistant.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.view.*
import android.widget.TextView
import com.nexus.assistant.R
import com.nexus.assistant.database.NexusDatabase
import com.nexus.assistant.database.NoteEntity
import com.nexus.assistant.databinding.ActivityNotesBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class NotesActivity : AppCompatActivity() {
    private lateinit var b: ActivityNotesBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityNotesBinding.inflate(layoutInflater)
        setContentView(b.root)

        loadNotes()

        b.btnBack.setOnClickListener { finish() }
        b.btnAddNote.setOnClickListener {
            val text = b.etNote.text.toString().trim()
            if (text.isEmpty()) return@setOnClickListener
            lifecycleScope.launch {
                NexusDatabase.get(this@NotesActivity).noteDao()
                    .insert(NoteEntity(title = "Note", content = text))
                runOnUiThread {
                    b.etNote.setText("")
                    loadNotes()
                    Toast.makeText(this@NotesActivity, "Note save!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun loadNotes() {
        lifecycleScope.launch {
            val notes = NexusDatabase.get(this@NotesActivity).noteDao().getAll()
            runOnUiThread {
                b.tvEmpty.visibility = if (notes.isEmpty()) View.VISIBLE else View.GONE
                val adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
                        object : RecyclerView.ViewHolder(LayoutInflater.from(p.context)
                            .inflate(R.layout.item_note, p, false)) {}
                    override fun getItemCount() = notes.size
                    override fun onBindViewHolder(h: RecyclerView.ViewHolder, i: Int) {
                        h.itemView.findViewById<TextView>(R.id.tvNoteContent).text = notes[i].content
                        h.itemView.findViewById<TextView>(R.id.tvNoteTime).text =
                            SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                                .format(Date(notes[i].timestamp))
                        h.itemView.setOnLongClickListener {
                            AlertDialog.Builder(this@NotesActivity)
                                .setMessage("Ye note delete karo?")
                                .setPositiveButton("Delete") { _, _ ->
                                    lifecycleScope.launch {
                                        NexusDatabase.get(this@NotesActivity).noteDao().delete(notes[i])
                                        runOnUiThread { loadNotes() }
                                    }
                                }.setNegativeButton("Nahi", null).show()
                            true
                        }
                    }
                }
                b.recyclerNotes.layoutManager = LinearLayoutManager(this@NotesActivity)
                b.recyclerNotes.adapter = adapter
            }
        }
    }
}

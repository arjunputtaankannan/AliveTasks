package com.example.alivetasks.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Toast
import com.example.alivetasks.R

class SingularNoteInputActivity : Activity() {

    private lateinit var noteEditText: EditText
    private lateinit var clearNoteButton: ImageButton
    private lateinit var copyNoteButton: ImageButton
    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_singular_note_input)
        window.setDimAmount(0.0f)

        appWidgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        noteEditText = findViewById(R.id.singular_note_edit_text)
        clearNoteButton = findViewById(R.id.clear_note_button)
        copyNoteButton = findViewById(R.id.copy_note_button)
        loadNote()

        noteEditText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                saveCurrentNote()
                hideKeyboard()
                finish()
                true
            } else {
                false
            }
        }

        clearNoteButton.setOnClickListener {
            noteEditText.setText("")
        }

        copyNoteButton.setOnClickListener {
            val textToCopy = noteEditText.text.toString()
            if (textToCopy.isNotEmpty()) {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Copied Note", textToCopy)
                clipboard.setPrimaryClip(clip)
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    Toast.makeText(this, "Note copied to clipboard", Toast.LENGTH_SHORT).show()
                }
            }
        }

        noteEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val isEmpty = s.isNullOrEmpty()
                clearNoteButton.visibility = if (isEmpty) View.GONE else View.VISIBLE
                copyNoteButton.visibility = if (isEmpty) View.GONE else View.VISIBLE 
            }
        })

        if (savedInstanceState == null) {
            showKeyboard()
        }
        val initialTextIsEmpty = noteEditText.text.isNullOrEmpty()
        clearNoteButton.visibility = if (initialTextIsEmpty) View.GONE else View.VISIBLE
        copyNoteButton.visibility = if (initialTextIsEmpty) View.GONE else View.VISIBLE 
    }

    override fun onResume() {
        super.onResume()
        if (::noteEditText.isInitialized) {
            noteEditText.requestFocus()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isFinishing && !isChangingConfigurations) {
            saveCurrentNote()
        }
    }

    override fun onBackPressed() {
        saveCurrentNote()
        hideKeyboard()
        super.onBackPressed()
    }

    private fun loadNote() {
        val prefs = getSharedPreferences(NoteWidgetItemFactory.PREFS_NAME, Context.MODE_PRIVATE)
        val noteText = prefs.getString(NoteWidgetItemFactory.PREF_PREFIX_KEY + appWidgetId, "")
        noteEditText.setText(noteText)
        noteEditText.setSelection(noteEditText.text.length)
    }

    private fun saveCurrentNote() {
        if (!::noteEditText.isInitialized) return

        val newText = noteEditText.text.toString()
        val prefs = getSharedPreferences(NoteWidgetItemFactory.PREFS_NAME, Context.MODE_PRIVATE).edit()
        prefs.putString(NoteWidgetItemFactory.PREF_PREFIX_KEY + appWidgetId, newText)
        prefs.commit()

        val updateIntent = Intent(this, NoteWidgetProvider::class.java).apply {
            action = NoteWidgetProvider.ACTION_NOTE_UPDATED
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        sendBroadcast(updateIntent)
    }

    private fun showKeyboard() {
        if (::noteEditText.isInitialized) {
            noteEditText.requestFocus()
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(noteEditText, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    private fun hideKeyboard() {
        if (::noteEditText.isInitialized) {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(noteEditText.windowToken, 0)
        }
    }
}

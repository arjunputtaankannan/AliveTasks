package com.example.alivetasks.widget

import androidx.activity.ComponentActivity
import androidx.activity.addCallback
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

class SingularNoteInputActivity : ComponentActivity() {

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
        val iconTint = getColorStateList(R.color.widget_text_color_dimmed)
        clearNoteButton.imageTintList = iconTint
        copyNoteButton.imageTintList = iconTint
        loadNote()
        onBackPressedDispatcher.addCallback(this) {
            saveCurrentNote()
            hideKeyboard()
            finish()
        }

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
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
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

    private fun loadNote() {
        val prefs = getSharedPreferences(NoteWidgetItemFactory.PREFS_NAME, MODE_PRIVATE)
        val noteText = prefs.getString(NoteWidgetItemFactory.PREF_PREFIX_KEY + appWidgetId, "")
        noteEditText.setText(noteText)
        noteEditText.setSelection(noteEditText.text.length)
    }

    private fun saveCurrentNote() {
        if (!::noteEditText.isInitialized) return

        val newText = noteEditText.text.toString()
        val prefs = getSharedPreferences(NoteWidgetItemFactory.PREFS_NAME, MODE_PRIVATE).edit()
        prefs.putString(NoteWidgetItemFactory.PREF_PREFIX_KEY + appWidgetId, newText)
        prefs.apply()

        val updateIntent = Intent(this, NoteWidgetProvider::class.java).apply {
            action = NoteWidgetProvider.ACTION_NOTE_UPDATED
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        sendBroadcast(updateIntent)
    }

    private fun showKeyboard() {
        if (::noteEditText.isInitialized) {
            noteEditText.requestFocus()
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(noteEditText, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    private fun hideKeyboard() {
        if (::noteEditText.isInitialized) {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(noteEditText.windowToken, 0)
        }
    }
}

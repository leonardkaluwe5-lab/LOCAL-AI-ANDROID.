
package com.leonard.localai

import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : AppCompatActivity() {

    private lateinit var modelStore: ModelStore
    private lateinit var database: ChatDatabase
    private lateinit var modelSpinner: Spinner
    private lateinit var chatLayout: LinearLayout
    private lateinit var statusText: TextView
    private var models: List<ModelInfo> = emptyList()

    private val preferences by lazy {
        getSharedPreferences("local_ai", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        modelStore = ModelStore(this)
        database = ChatDatabase(this)

        createInterface()
        refreshModels()
        loadHistory()

        statusText.text = try {
            nativeGetStatus()
        } catch (error: Exception) {
            "Native engine unavailable."
        }
    }

    private fun createInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 12)
            setBackgroundColor(0xFF101014.toInt())
        }

        val title = TextView(this).apply {
            text = "LOCAL AI"
            textSize = 27f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }

        statusText = TextView(this).apply {
            textSize = 12f
            setTextColor(0xFFBBBBBB.toInt())
            gravity = Gravity.CENTER
        }

        modelSpinner = Spinner(this)

        val importButton = Button(this).apply {
            text = "Import GGUF Model"
        }

        val picker = registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                try {
                    val imported = modelStore.importModel(uri)
                    Toast.makeText(
                        this,
                        "Imported: ${imported.name}",
                        Toast.LENGTH_LONG
                    ).show()
                    refreshModels(imported.path)
                } catch (error: Exception) {
                    Toast.makeText(
                        this,
                        error.message ?: "Import failed",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        importButton.setOnClickListener {
            picker.launch(arrayOf("*/*"))
        }

        val scroll = ScrollView(this)
        chatLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(4, 8, 4, 8)
        }

        scroll.addView(chatLayout)

        val input = EditText(this).apply {
            hint = "Type your message..."
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFFAAAAAA.toInt())
            setSingleLine(false)
        }

        val sendButton = Button(this).apply {
            text = "Send"
        }

        sendButton.setOnClickListener {
            val message = input.text.toString().trim()

            if (message.isEmpty()) return@setOnClickListener

            val selected = models.getOrNull(
                modelSpinner.selectedItemPosition
            )

            if (selected == null) {
                Toast.makeText(
                    this,
                    "Import a GGUF model first.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            database.saveMessage("user", message)
            addMessage("You", message)

            val notice =
                "Your message is saved. The llama.cpp inference " +
                "engine is not connected yet."

            database.saveMessage("system", notice)
            addMessage("LOCAL AI", notice)

            input.text.clear()
        }

        val clearButton = Button(this).apply {
            text = "Clear History"
            setOnClickListener {
                database.clearHistory()
                chatLayout.removeAllViews()
                Toast.makeText(
                    this,
                    "Conversation history cleared.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        root.addView(title)
        root.addView(statusText)
        root.addView(importButton)
        root.addView(modelSpinner)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )
        root.addView(input)
        root.addView(sendButton)
        root.addView(clearButton)

        setContentView(root)
    }

    private fun refreshModels(selectedPath: String? = null) {
        models = modelStore.getModels()

        val names = if (models.isEmpty()) {
            listOf("No models imported")
        } else {
            models.map { it.name }
        }

        modelSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            names
        )

        val savedPath = selectedPath
            ?: preferences.getString("selected_model", null)

        val index = models.indexOfFirst {
            it.path == savedPath
        }

        if (index >= 0) {
            modelSpinner.setSelection(index)
        }

        modelSpinner.onItemSelectedListener =
            object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(
                    parent: android.widget.AdapterView<*>?
                ) {}

                override fun onItemSelected(
                    parent: android.widget.AdapterView<*>?,
                    view: android.view.View?,
                    position: Int,
                    id: Long
                ) {
                    models.getOrNull(position)?.let {
                        preferences.edit()
                            .putString("selected_model", it.path)
                            .apply()
                    }
                }
            }
    }

    private fun loadHistory() {
        database.getMessages().forEach {
            val sender = when (it.role) {
                "user" -> "You"
                "system" -> "LOCAL AI"
                else -> it.role
            }
            addMessage(sender, it.message)
        }
    }

    private fun addMessage(sender: String, message: String) {
        val text = TextView(this).apply {
            text = "$sender:\n$message"
            textSize = 15f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(8, 10, 8, 10)
        }

        chatLayout.addView(text)
    }

    private external fun nativeGetStatus(): String

    companion object {
        init {
            System.loadLibrary("localai")
        }
    }
}

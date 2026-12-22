
package com.leonard.localai

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class ChatDatabase(context: Context) :
    SQLiteOpenHelper(context, "local_ai_history.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE messages (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                role TEXT NOT NULL,
                message TEXT NOT NULL,
                timestamp INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        // Database migrations will be added when the schema changes.
    }

    fun saveMessage(role: String, message: String) {
        val values = ContentValues().apply {
            put("role", role)
            put("message", message)
            put("timestamp", System.currentTimeMillis())
        }

        writableDatabase.insert("messages", null, values)
    }

    fun getMessages(): List<ChatMessage> {
        val result = mutableListOf<ChatMessage>()

        readableDatabase.rawQuery(
            "SELECT * FROM messages ORDER BY id ASC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    ChatMessage(
                        cursor.getLong(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getLong(3)
                    )
                )
            }
        }

        return result
    }

    fun clearHistory() {
        writableDatabase.delete("messages", null, null)
    }
}

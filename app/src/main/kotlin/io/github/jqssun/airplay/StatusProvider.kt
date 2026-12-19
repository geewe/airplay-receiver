package io.github.jqssun.airplay

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri

/**
 * Read-only status endpoint: content://io.github.jqssun.airplay.status (protected by DUMP permission).
 * Returns a single row with column "json".
 */
class StatusProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val prefs = context?.getSharedPreferences(Prefs.NAME, android.content.Context.MODE_PRIVATE)
        val fallbackName = prefs?.getString(Prefs.SERVER_NAME.key, Prefs.SERVER_NAME.def)
            ?: Prefs.SERVER_NAME.def
        val cursor = MatrixCursor(arrayOf("json"))
        cursor.addRow(arrayOf(AirplayStatus.toJson(fallbackName)))
        return cursor
    }

    override fun getType(uri: Uri): String = "application/json"
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = 0
}

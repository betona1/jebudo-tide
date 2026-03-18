package com.betona.jebudo.domain

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri

data class AlarmSound(
    val id: String,
    val name: String,
    val category: SoundCategory,
    val uri: Uri? = null
)

enum class SoundCategory(val label: String) {
    SYSTEM("기본 알람"),
    CUSTOM("내 MP3")
}

object SoundCatalog {
    const val DEFAULT_SOUND_ID = "system_default"

    fun getSystemSounds(context: Context): List<AlarmSound> {
        val list = mutableListOf<AlarmSound>()

        // Default alarm sound
        list.add(AlarmSound(
            "system_default", "기본 알람",
            SoundCategory.SYSTEM,
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        ))

        // Load all system alarm sounds (deduplicated by title)
        try {
            val manager = RingtoneManager(context)
            manager.setType(RingtoneManager.TYPE_ALARM)
            val cursor = manager.cursor
            val seen = mutableSetOf<String>()
            while (cursor.moveToNext()) {
                val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX)
                if (title !in seen) {
                    seen.add(title)
                    val uri = manager.getRingtoneUri(cursor.position)
                    list.add(AlarmSound("system_${cursor.position}", title, SoundCategory.SYSTEM, uri))
                }
            }
        } catch (_: Exception) {}

        return list
    }

    fun getCustomSounds(context: Context): List<AlarmSound> {
        val prefs = context.getSharedPreferences("jebudo_custom_sounds", Context.MODE_PRIVATE)
        val all = prefs.all
        return all.entries.mapNotNull { (key, value) ->
            val uriStr = value as? String ?: return@mapNotNull null
            val name = key.removePrefix("mp3_")
            AlarmSound("custom_$key", name, SoundCategory.CUSTOM, Uri.parse(uriStr))
        }
    }

    fun addCustomSound(context: Context, name: String, uri: Uri): String {
        val prefs = context.getSharedPreferences("jebudo_custom_sounds", Context.MODE_PRIVATE)
        val key = "mp3_$name"
        // Persist URI permission
        try {
            context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {}
        prefs.edit().putString(key, uri.toString()).apply()
        return "custom_$key"
    }

    fun removeCustomSound(context: Context, id: String) {
        val prefs = context.getSharedPreferences("jebudo_custom_sounds", Context.MODE_PRIVATE)
        val key = id.removePrefix("custom_")
        prefs.edit().remove(key).apply()
    }

    fun getById(context: Context, id: String): AlarmSound {
        if (id.startsWith("custom_")) {
            val customs = getCustomSounds(context)
            return customs.find { it.id == id } ?: getSystemSounds(context)[0]
        }
        val systems = getSystemSounds(context)
        return systems.find { it.id == id } ?: systems[0]
    }

    fun getUriById(context: Context, id: String): Uri {
        val sound = getById(context, id)
        return sound.uri ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
    }
}

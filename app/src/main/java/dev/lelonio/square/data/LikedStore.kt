package dev.lelonio.square.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Tracks the listener has liked ("Tus me gusta").
 *
 * Persisted on this device and updated whenever a heart is added or removed,
 * so the notification, the lock screen and the player share one state without
 * waiting on a network round-trip.
 */
class LikedStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val saveLock = Mutex()

    private val _liked = MutableStateFlow(load())
    val likedTracks: StateFlow<Set<String>> = _liked.asStateFlow()

    fun isLiked(uri: String?): Boolean = uri != null && uri in _liked.value

    fun seed(uris: Collection<String>) {
        if (uris.isEmpty()) return
        var changed = false
        _liked.update { current ->
            val updated = current + uris
            changed = updated.size != current.size
            updated
        }
        if (changed) save()
    }

    /**
     * The whole set for one source, as that source has it now: the songs under
     * [prefix] become exactly [uris], and the other source's are left alone.
     * Unlike [seed] this also takes back a heart removed somewhere else.
     */
    fun replaceSource(prefix: String, uris: Collection<String>) {
        var changed = false
        _liked.update { current ->
            val updated = current.filterNot { it.startsWith(prefix) }.toSet() + uris.filter { it.startsWith(prefix) }
            changed = updated != current
            updated
        }
        if (changed) save()
    }

    fun add(uri: String) {
        var changed = false
        _liked.update { current ->
            if (uri in current) current
            else {
                changed = true
                current + uri
            }
        }
        if (changed) save()
    }

    fun remove(uri: String) {
        var changed = false
        _liked.update { current ->
            if (uri !in current) current
            else {
                changed = true
                current - uri
            }
        }
        if (changed) save()
    }

    fun toggle(uri: String): Boolean {
        var nowLiked = false
        _liked.update { current ->
            if (uri in current) {
                nowLiked = false
                current - uri
            } else {
                nowLiked = true
                current + uri
            }
        }
        save()
        return nowLiked
    }

    private fun load(): Set<String> =
        prefs.getStringSet(KEY_LIKED, null)?.toSet() ?: emptySet()

    private fun save() {
        scope.launch {
            saveLock.withLock {
                val snapshot = _liked.value.toSet()
                prefs.edit().putStringSet(KEY_LIKED, snapshot).apply()
            }
        }
    }

    private companion object {
        const val FILE_NAME = "square_liked_tracks"
        const val KEY_LIKED = "liked_tracks"
    }
}

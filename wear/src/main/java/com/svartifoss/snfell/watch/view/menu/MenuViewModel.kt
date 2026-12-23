package com.svartifoss.snfell.watch.view.menu

import android.app.Application
import android.content.SharedPreferences
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.svartifoss.snfell.common.CustomLists
import com.svartifoss.snfell.proto.CustomList
import com.svartifoss.snfell.watch.communication.CustomListWithBitmaps
import com.svartifoss.snfell.watch.communication.PhoneConnection
import com.svartifoss.snfell.watch.view.shortcut.ShortcutTracksSource
import com.svartifoss.snfell.watch.config.ButtonAction
import com.svartifoss.snfell.watch.config.PreferencesBus
import com.svartifoss.snfell.watch.config.WatchActionMenuProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Drives [MenuActivity]. Only supplies the data to *display* - executing the picked entry is
 * MainActivity's job (via its own MusicViewModel), because watch-executed actions (volume,
 * search, ...) raise events like the volume popup that only MainActivity can render.
 */
@HiltViewModel
class MenuViewModel @Inject constructor(
        application: Application,
        private val phoneConnection: PhoneConnection
) : ViewModel() {

    private val actionMenuProvider =
            WatchActionMenuProvider(application, viewModelScope, phoneConnection.rawActionMenuConfig)

    /** The configurable actions-menu entries, decoded from the phone's config DataItem. */
    val actions: LiveData<List<ButtonAction>> = actionMenuProvider.config

    /**
     * The latest list the phone pushed for the menu: search results, a library page, ...
     *
     * Only a newer one takes it off the screen. The connection lets go of its lists while no screen
     * is on, and the rows still have to be here when the wrist comes back up.
     */
    val customList = MediatorLiveData<CustomListWithBitmaps?>().apply {
        value = phoneConnection.menuList.value
        // Observed because lists are decoded only while something does.
        addSource(phoneConnection.customList) { }
        addSource(phoneConnection.menuList) { list -> if (list != null) value = list }
    }

    /** Dedicated, persistent cache. The generic-list source is a compatibility fallback for a
     * phone build that still responds on the old transient path. */
    val streamingShortcuts = MediatorLiveData<CustomListWithBitmaps>().apply {
        addSource(phoneConnection.streamingShortcuts) { list ->
            if (list?.listId == CustomLists.PLAYLIST_SHORTCUTS) value = list
        }
        addSource(phoneConnection.customList) { list ->
            if (list?.listId == CustomLists.PLAYLIST_SHORTCUTS) value = list
        }
    }

    val preferences: LiveData<SharedPreferences> = PreferencesBus

    /** The playing cover, for the album colour the menu is washed in. */
    val albumArt = phoneConnection.albumArt

    /** Where the open shortcut's screen asks the phone for its songs. */
    val shortcutTracksSource = ShortcutTracksSource(phoneConnection.shortcutTracks) { link, explicit, id ->
        phoneConnection.requestShortcutTracks(link, explicit, id)
    }

    /** Deletes one entry from a watch-managed deletable custom list (currently just search
     *  history) - the phone re-pushes the updated list afterwards, updating [customList]. */
    fun deleteCustomListEntry(listId: String, entryId: String) {
        launchSilently { phoneConnection.deleteCustomListItem(listId, entryId) }
    }

    /**
     * Selects an entry without closing the menu, for rows whose result is another list rather than
     * playback - currently walking into a library folder. The phone answers by pushing the next
     * page, which lands in [customList] and swaps the content in place.
     */
    fun selectCustomListEntry(listId: String, entryId: String) {
        launchSilently { phoneConnection.executeCustomMenuAction(listId, entryId) }
    }

    /** Adds a playable search result to the end of the phone player's queue, keeping the menu open. */
    fun enqueueSearchResult(entry: CustomList.ListEntry) {
        launchSilently { phoneConnection.enqueueCustomListEntry(entry) }
    }

    /**
     * Sends to the phone without letting a failed send take the app down.
     *
     * The phone's node id is cached, so a send issued in the moment between the phone going out
     * of range and the connection noticing is a message to a node that is no longer there, and it
     * fails with an ApiException. Uncaught in viewModelScope that is a crash; the menu has nothing
     * better to do with the failure than log it, the same stance the progress and volume screens
     * take.
     */
    private fun launchSilently(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Menu command could not reach the phone")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        // Detach the provider's observeForever hook on PhoneConnection's (@Singleton) LiveData.
        actionMenuProvider.destroy()
    }
}

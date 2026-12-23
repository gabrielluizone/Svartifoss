package com.svartifoss.snfell.watch.view.menu

import android.content.SharedPreferences
import com.matejdro.wearutils.preferences.definition.Preferences
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.watch.communication.CustomListWithBitmaps

/**
 * Which list the menu showed last, by the time the phone stamped on it.
 *
 * The player opens the menu when a list arrives that has not been shown, so whoever shows one has to
 * say so here. The menu itself did not: the pages of the library it walked through were all new to
 * the player underneath, which opened the last of them again as soon as the menu closed.
 */
internal object DisplayedMenuList {
    fun isNew(preferences: SharedPreferences, list: CustomListWithBitmaps): Boolean =
            Preferences.getString(preferences, MiscPreferences.LAST_MENU_DISPLAYED) !=
                    list.listTimestamp.toString()

    fun remember(preferences: SharedPreferences, list: CustomListWithBitmaps) {
        if (!isNew(preferences, list)) return
        val editor = preferences.edit()
        Preferences.putString(
                editor, MiscPreferences.LAST_MENU_DISPLAYED, list.listTimestamp.toString())
        editor.apply()
    }
}

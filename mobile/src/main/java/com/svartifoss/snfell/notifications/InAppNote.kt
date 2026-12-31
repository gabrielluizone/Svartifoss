package com.svartifoss.snfell.notifications

/**
 * What a Firebase In-App Messaging campaign says, without the colours and the layout the console
 * asks for: the app draws every message in its own look, so that a message never arrives as a white
 * card with a blue button over a dark page.
 */
internal data class InAppNote(
        val id: String,
        val title: String,
        val body: String,
        val imageUrl: String?,
        /** At most two; the first is the one that stands out. */
        val buttons: List<Link>,
        /** Where a tap on the picture leads. Only a campaign that is nothing but a picture has it. */
        val pictureLink: Link?,
        /** The console's "Top banner", which passes by instead of asking for an answer. */
        val passing: Boolean
) {
    /**
     * [action] is the position in the campaign's own list, which is what Firebase wants back when it
     * is pressed. A button without a [url] only closes the message.
     */
    data class Link(val label: String, val url: String?, val action: Int)

    /** The page the message is about, for the history: that of the first button with one. */
    val url: String? get() = buttons.firstNotNullOfOrNull { it.url } ?: pictureLink?.url

    /** Kept with the pushes, and already read, since it was on the screen. */
    fun asAnnouncement(now: Long, appName: String): Announcement? = AnnouncementHistory.of(
            messageId = "in-app:$id", title = title, body = body, url = url, imageUrl = imageUrl,
            sentAt = now, now = now, appName = appName, read = true)

    companion object {
        private const val MAX_BUTTONS = 2

        /**
         * Null when the campaign has nothing the app can show. [actions] are the label and the
         * address of each of its buttons, in the campaign's order.
         */
        fun of(id: String, title: String?, body: String?, imageUrl: String?,
               actions: List<Pair<String?, String?>>, passing: Boolean): InAppNote? {
            val heading = title?.trim().orEmpty()
            val text = body?.trim().orEmpty()
            val picture = AnnouncementLink.picture(imageUrl)
            val hasText = heading.isNotEmpty() || text.isNotEmpty()
            if (!hasText && picture == null) return null

            val links = actions.mapIndexed { index, (label, url) ->
                Link(label?.trim().orEmpty(), AnnouncementLink.accepted(url), index)
            }
            return InAppNote(id, heading, text, picture,
                    buttons = links.filter { it.label.isNotEmpty() }.take(MAX_BUTTONS),
                    pictureLink = links.firstOrNull { it.label.isEmpty() && it.url != null },
                    // A picture alone needs the room of the full message.
                    passing = passing && hasText)
        }
    }
}

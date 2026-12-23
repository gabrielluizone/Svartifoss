package com.svartifoss.snfell.music

/** Larger versions of the cover address a service publishes, best first and ending with the
 *  published one. YouTube does not keep every size for every video, so each is only worth a try. */
internal object LargeCoverUrl {
    private val youTube = Regex("""^(https://i\d*\.ytimg\.com/vi/[^/?]+/)(?:hq|mq|sd)?default\.jpg$""")

    fun candidates(published: String): List<String> {
        val folder = youTube.find(published)?.groupValues?.get(1) ?: return listOf(published)
        return listOf(folder + "maxresdefault.jpg", folder + "sddefault.jpg", published).distinct()
    }
}

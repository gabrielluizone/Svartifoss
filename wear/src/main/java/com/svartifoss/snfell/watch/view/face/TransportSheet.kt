package com.svartifoss.snfell.watch.view.face

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.svartifoss.snfell.common.glass.GlassCut
import com.svartifoss.snfell.common.glass.GlassLook
import com.svartifoss.snfell.common.glass.GlassOrder
import com.svartifoss.snfell.common.glass.GlassTint
import com.svartifoss.snfell.watch.view.glass.glass

/** The sheet of glass that previous, play and next lie on, under them. [cut] is given in dp of the
 *  [screen] that this fills. */
@Composable
internal fun TransportSheet(look: GlassLook, cut: GlassCut, screen: Dp, state: NowPlayingFaceState) {
    val tints = remember(look, cut, state.accentColor) {
        val tint = GlassTint.sheet(look.tone, state.accentColor)
        cut.pieces.map { tint }
    }
    Box(Modifier.size(screen).glass(state.glassBehind) { place ->
        listOf(GlassOrder(look.style, cut, tints, place))
    })
}

package com.svartifoss.snfell.screenshots

import android.view.View
import android.widget.LinearLayout
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.svartifoss.snfell.R
import com.svartifoss.snfell.quickstart.WelcomeActivity
import com.svartifoss.snfell.quickstart.WelcomeButtonRow
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WelcomeButtonRowTest {
    @Test
    fun bothButtonsUseTheWholeColumnWhenStackedAfterResizing() {
        ActivityScenario.launch(WelcomeActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val screen = activity.layoutInflater.inflate(R.layout.activity_welcome, null)
                val row = screen.findViewById<WelcomeButtonRow>(R.id.welcome_buttons)
                val density = activity.resources.displayMetrics.density
                for (direction in listOf(View.LAYOUT_DIRECTION_LTR, View.LAYOUT_DIRECTION_RTL)) {
                    row.layoutDirection = direction
                    for (wide in listOf(false, true, false)) {
                        val width = ((if (wide) 1000 else 190) * density).toInt()
                        row.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
                        row.layout(0, 0, width, row.measuredHeight)
                        assertEquals(if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL, row.orientation)
                        if (!wide) {
                            for (index in 0 until row.childCount) {
                                assertEquals(0, row.getChildAt(index).left)
                                assertEquals(width, row.getChildAt(index).right)
                            }
                        }
                    }
                }
            }
        }
    }
}

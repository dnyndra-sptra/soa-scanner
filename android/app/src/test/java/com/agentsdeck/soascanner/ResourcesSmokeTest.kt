package com.agentsdeck.soascanner

import android.content.Context
import androidx.core.content.res.ResourcesCompat
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ResourcesSmokeTest {
    @Test
    fun all_drawables_and_fonts_load() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val drawables = listOf(
            R.drawable.ic_back, R.drawable.ic_chev_down, R.drawable.ic_kebab, R.drawable.ic_plus,
            R.drawable.ic_minus, R.drawable.ic_close, R.drawable.ic_undo, R.drawable.ic_search,
            R.drawable.ic_history, R.drawable.ic_pause, R.drawable.ic_play, R.drawable.ic_trash,
            R.drawable.ic_sliders, R.drawable.ic_share, R.drawable.ic_scan, R.drawable.ic_check,
            R.drawable.ic_pencil, R.drawable.ic_arrow_right, R.drawable.ic_file, R.drawable.ic_bolt,
            R.drawable.ic_flag, R.drawable.ic_info, R.drawable.logo_gramedia, R.drawable.ic_launcher_foreground
        )
        for (id in drawables) {
            assertNotNull("drawable resource $id gagal dimuat", context.getDrawable(id))
        }
        val fonts = listOf(
            R.font.inter_regular, R.font.inter_medium, R.font.inter_semibold,
            R.font.inter_bold, R.font.inter_extrabold
        )
        for (id in fonts) {
            assertNotNull("font resource $id gagal dimuat", ResourcesCompat.getFont(context, id))
        }
    }
}

package com.aistudio.nightpatrol

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aistudio.nightpatrol.model.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppNameResourceTest {
    @Test
    fun `app name resolves from the string resources`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertEquals("夜巡模拟器", context.getString(R.string.app_name))
    }

    @Test
    fun `every difficulty exposes a distinct non blank label`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val labels = Difficulty.entries.map { context.getString(it.displayNameRes) }

        assertTrue(labels.none { it.isBlank() })
        assertEquals(labels.size, labels.toSet().size)
    }
}

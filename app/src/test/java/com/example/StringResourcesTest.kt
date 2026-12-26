package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en")
class StringResourcesTest {
    @Test
    fun apostrophesAndFormatArgumentsArePreserved() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertEquals("You don't have any custom playlists yet.", context.getString(R.string.empty_custom_playlists))
        assertEquals("Couldn't open the write permission request", context.getString(R.string.label_write_permission_request_failed))
        assertEquals("You're on the latest version (v2.3.2)", context.getString(R.string.message_app_up_to_date, "2.3.2"))
    }
}

package app.grapheneos.camera.ui.viewfinder.navigation

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.XmlResourceParser
import android.util.Xml
import androidx.test.core.app.ApplicationProvider
import app.grapheneos.camera.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
class CameraShortcutTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun cameraShortcutOf_mapsKnownShortcutExtras() {
        CameraShortcut.entries.forEach { shortcut ->
            assertEquals(shortcut, cameraShortcutOf(shortcutIntent(shortcut.extraValue)))
        }
    }

    @Test
    fun cameraShortcutOf_ignoresOtherIntents() {
        assertNull(cameraShortcutOf(null))
        assertNull(cameraShortcutOf(Intent(Intent.ACTION_MAIN)))
        assertNull(cameraShortcutOf(shortcutIntent("unknown")))
    }

    @Test
    fun shortcutsXml_cameraShortcutsMatchTheLauncherIntent() {
        // Otherwise the app icon starts another MainActivity on top of a camera a shortcut opened.
        val launcherIntent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(context.packageName, "app.grapheneos.camera.ui.activities.MainActivity")
        val byId = parseShortcuts().associateBy { it.id }

        listOf("record_video", "take_selfie").forEach { id ->
            assertTrue(id, launcherIntent.filterEquals(byId.getValue(id).intent))
        }
    }

    @Test
    fun shortcutsXml_declaresExportedShortcutsForCurrentPackage() {
        val shortcuts = parseShortcuts()

        assertEquals(listOf("scan_code", "record_video", "take_selfie"), shortcuts.map { it.id })
        shortcuts.forEach { shortcut ->
            assertTrue(shortcut.shortLabel.isNotEmpty())
            assertNotNull(context.getDrawable(shortcut.iconRes))

            val component = requireNotNull(shortcut.intent.component)
            assertEquals(context.packageName, component.packageName)
            assertTrue(context.packageManager.getActivityInfo(component, 0).exported)
        }

        val byId = shortcuts.associateBy { it.id }
        assertEquals(
            ComponentName(context.packageName, "app.grapheneos.camera.ui.activities.QrTile"),
            byId.getValue("scan_code").intent.component,
        )
        assertEquals(
            ComponentName(context.packageName, "app.grapheneos.camera.ui.activities.MainActivity"),
            byId.getValue("record_video").intent.component,
        )
        assertEquals(
            CameraShortcut.RECORD_VIDEO,
            cameraShortcutOf(byId.getValue("record_video").intent),
        )
        assertEquals(
            ComponentName(context.packageName, "app.grapheneos.camera.ui.activities.MainActivity"),
            byId.getValue("take_selfie").intent.component,
        )
        assertEquals(
            CameraShortcut.TAKE_SELFIE,
            cameraShortcutOf(byId.getValue("take_selfie").intent),
        )
    }

    private fun shortcutIntent(extraValue: String): Intent {
        return Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .putExtra(EXTRA_CAMERA_SHORTCUT, extraValue)
    }

    private fun parseShortcuts(): List<ParsedShortcut> {
        val results = mutableListOf<ParsedShortcut>()

        context.resources.getXml(R.xml.shortcuts).use { parser ->
            var current: ShortcutBuilder? = null
            var event = parser.eventType

            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> when (parser.name) {
                        "shortcut" -> current = startShortcut(parser)
                        "intent" -> current?.readIntent(parser)
                    }

                    XmlPullParser.END_TAG -> if (parser.name == "shortcut") {
                        results += requireNotNull(current).build()
                        current = null
                    }
                }
                event = parser.next()
            }
        }

        return results
    }

    private fun startShortcut(parser: XmlResourceParser): ShortcutBuilder {
        return ShortcutBuilder(
            id = parser.getAttributeValue(ANDROID_NS, "shortcutId"),
            shortLabel = resolveString(parser, "shortcutShortLabel"),
            iconRes = parser.getAttributeResourceValue(ANDROID_NS, "icon", 0),
        )
    }

    private fun ShortcutBuilder.readIntent(parser: XmlResourceParser) {
        // Android's ShortcutParser reads targetPackage via getNonResourceString,
        // so a @string reference fails at runtime with "App isn't installed".
        assertEquals(0, parser.getAttributeResourceValue(ANDROID_NS, "targetPackage", 0))
        intent = Intent.parseIntent(
            context.resources,
            parser,
            Xml.asAttributeSet(parser),
        )
    }

    private fun resolveString(
        parser: XmlResourceParser,
        attribute: String,
    ): String? {
        val resourceId = parser.getAttributeResourceValue(ANDROID_NS, attribute, 0)

        return when {
            resourceId != 0 -> context.getString(resourceId)
            else -> parser.getAttributeValue(ANDROID_NS, attribute)
        }
    }

    private class ShortcutBuilder(
        val id: String?,
        val shortLabel: String?,
        val iconRes: Int,
    ) {
        var intent: Intent? = null

        fun build(): ParsedShortcut {
            return ParsedShortcut(
                id = requireNotNull(id),
                shortLabel = requireNotNull(shortLabel),
                iconRes = iconRes,
                intent = requireNotNull(intent),
            )
        }
    }

    private data class ParsedShortcut(
        val id: String,
        val shortLabel: String,
        val iconRes: Int,
        val intent: Intent,
    )

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    }
}

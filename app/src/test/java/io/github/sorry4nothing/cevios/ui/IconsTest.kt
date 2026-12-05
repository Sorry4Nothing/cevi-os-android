package io.github.sorry4nothing.cevios.ui

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

/** Die Icons des Design Systems (Komponente «Icons») liegen als Strich-Icons mit Strichstärke 1.8 und runden Enden vor. */
class IconsTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private val drawables = listOf(File("src/main/res/drawable"), File("app/src/main/res/drawable")).first { it.isDirectory }

    /** Die Liste «übernommen und ergänzt» aus dem Design System. */
    private val added = listOf(
        "trash", "link", "filter", "car", "bed", "swap", "cart", "arrow_up", "arrow_down", "external", "moon", "sun", "device", "mail",
        "inbox", "at", "columns", "list", "undo", "copy", "edit", "print", "route", "flag", "medical", "grid", "megaphone", "hourglass",
        "checklist", "key", "sliders", "cloud_off",
    )

    @Test
    fun everyIconOfTheDesignSystemExists() {
        val missing = added.filterNot { File(drawables, "ic_$it.xml").isFile }
        assertTrue("Es fehlen: $missing", missing.isEmpty())
    }

    @Test
    fun theNewIconsAreOutlinesWithRoundEnds() {
        added.forEach { name ->
            val text = File(drawables, "ic_$name.xml").readText()
            assertTrue("$name: 24 dp", text.contains("android:width=\"24dp\"") && text.contains("android:viewportWidth=\"24\""))
            assertTrue("$name: Strich 1.8", text.contains("android:strokeWidth=\"1.8\""))
            assertTrue("$name: runde Enden", text.contains("android:strokeLineCap=\"round\"") && text.contains("android:strokeLineJoin=\"round\""))
            assertTrue("$name: keine Füllung", text.contains("android:fillColor=\"@android:color/transparent\""))
        }
    }

    @Test
    fun theLogoKeepsItsBrandColors() {
        val text = File(drawables, "ic_logo.xml").readText()
        assertTrue(text.contains("#C41333") && text.contains("#323394"))
    }
}

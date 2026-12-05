package io.github.sorry4nothing.cevios.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout

/** Die Werte in `ui/theme/` sind genau die des Design Systems: `src/test/resources/design/tokens.json` (Version 3). */
class TokensTest {
    @get:Rule
    val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private val root: JsonObject = run {
        val text = checkNotNull(javaClass.classLoader?.getResourceAsStream("design/tokens.json")) { "tokens.json fehlt" }
            .bufferedReader().use { it.readText() }
        Json.parseToJsonElement(text).jsonObject
    }

    private fun tokens(section: String): JsonArray = root.getValue(section).jsonObject.getValue("tokens").jsonArray

    private fun String.px(): Float = removeSuffix("px").toFloat()

    // ---- Farben ----

    private fun parse(value: String, all: Map<String, String>): Color {
        val v = value.trim()
        Regex("""\{(.+)}""").matchEntire(v)?.let { return parse(all.getValue(it.groupValues[1]), all) }
        if (v.startsWith("#")) return Color(0xFF000000L or v.drop(1).toLong(16))
        val rgba = checkNotNull(Regex("""rgba\((\d+), (\d+), (\d+), ([\d.]+)\)""").matchEntire(v)) { "Unbekanntes Farbformat: $v" }
        val (r, g, b) = rgba.groupValues.drop(1).take(3).map { it.toInt() }
        val a = (rgba.groupValues[4].toFloat() * 255).roundToInt()
        return Color(red = r, green = g, blue = b, alpha = a)
    }

    private fun roles(p: Palette): Map<String, Color> = mapOf(
        "surface" to p.scheme.surface,
        "surface-container-low" to p.scheme.surfaceContainerLow,
        "surface-container" to p.scheme.surfaceContainer,
        "surface-container-high" to p.scheme.surfaceContainerHigh,
        "on-surface" to p.scheme.onSurface,
        "on-surface-variant" to p.scheme.onSurfaceVariant,
        "outline" to p.scheme.outline,
        "outline-variant" to p.scheme.outlineVariant,
        "ref-cevi-red" to p.scheme.primary,
        "ref-cevi-blue" to p.scheme.secondary,
        "primary" to p.scheme.primary,
        "on-primary" to p.scheme.onPrimary,
        "primary-text" to p.extra.primaryText,
        "secondary" to p.scheme.secondary,
        "on-secondary" to p.scheme.onSecondary,
        "on-secondary-muted" to p.extra.onSecondaryMuted,
        "secondary-container" to p.scheme.secondaryContainer,
        "on-secondary-container" to p.scheme.onSecondaryContainer,
        "accent" to p.extra.accent,
        "on-accent" to p.extra.onAccent,
        "focus" to p.extra.focus,
        "error" to p.scheme.error,
        "error-container" to p.scheme.errorContainer,
        "on-error-container" to p.scheme.onErrorContainer,
        "success-container" to p.extra.successContainer,
        "on-success-container" to p.extra.onSuccessContainer,
        "warning-container" to p.extra.warningContainer,
        "on-warning-container" to p.extra.onWarningContainer,
        "stufe-container" to p.extra.ageGroupContainer,
        "on-stufe-container" to p.extra.onAgeGroupContainer,
        "disabled-container" to p.extra.disabledContainer,
        "on-disabled" to p.extra.onDisabled,
        "state-pressed" to p.extra.statePressed,
        "inverse-surface" to p.scheme.inverseSurface,
        "inverse-on-surface" to p.scheme.inverseOnSurface,
        "scrim" to p.scheme.scrim,
        "skeleton" to p.extra.skeleton,
        "logo-red" to CeviLogo.red,
        "logo-blue" to CeviLogo.blue,
    )

    @Test
    fun everyColorTokenMatchesInBothThemes() {
        val color = root.getValue("color").jsonObject
        val rows = color.getValue("tokens").jsonArray.map { it.jsonObject }
        listOf("nacht" to CeviNight, "tag" to CeviDay).forEach { (theme, palette) ->
            val raw = rows.associate { it.getValue("name").jsonPrimitive.content to it.getValue("value").jsonObject.getValue(theme).jsonPrimitive.content }
            val roles = roles(palette)
            assertEquals("Token ohne Rolle oder Rolle ohne Token ($theme)", raw.keys, roles.keys)
            raw.forEach { (name, value) ->
                val expected = parse(value, raw)
                assertEquals("$theme: $name", expected.toArgb(), roles.getValue(name).toArgb())
            }
        }
    }

    @Test
    fun logoColorsAreFixed() {
        assertEquals(0xFFC41333.toInt(), CeviLogo.red.toArgb())
        assertEquals(0xFF323394.toInt(), CeviLogo.blue.toArgb())
    }

    // ---- Schrift ----

    @Test
    fun everyTextStyleMatchesNormalAndAt200Percent() {
        val styles = root.getValue("type").jsonObject.getValue("groups").jsonArray.flatMap { it.jsonObject.getValue("styles").jsonArray }.map { it.jsonObject }
        assertEquals(styles.map { it.getValue("name").jsonPrimitive.content }.toSet(), CeviType.all.keys)
        styles.forEach { s ->
            val name = s.getValue("name").jsonPrimitive.content
            val token = CeviType.all.getValue(name)
            assertEquals("$name Grösse", s.getValue("fontSize").jsonPrimitive.content.px(), token.size.toFloat(), 0f)
            assertEquals("$name Zeile", s.getValue("lineHeight").jsonPrimitive.content.px(), token.line.toFloat(), 0f)
            assertEquals("$name Gewicht", s.getValue("fontWeight").jsonPrimitive.content.toInt(), token.weight)
            assertEquals("$name Laufweite", s.getValue("letterSpacing").jsonPrimitive.content.removeSuffix("em").toFloat(), token.spacing, 0f)
            val large = checkNotNull(Regex("""Bei 200 %: (\d+)/(\d+)""").find(s.getValue("usage").jsonPrimitive.content)) { "$name: Wert bei 200 % fehlt" }
            assertEquals("$name Grösse bei 200 %", large.groupValues[1].toInt(), token.atLargeSize)
            assertEquals("$name Zeile bei 200 %", large.groupValues[2].toInt(), token.atLargeLine)
        }
    }

    @Test
    fun largeTextGrowsButNeverLinearlyAndKeepsItsLineRoom() {
        CeviType.all.forEach { (name, t) ->
            assertTrue("$name wächst bei 200 %", t.atLargeSize > t.size)
            assertTrue("$name wächst nicht über das Doppelte", t.atLargeSize <= 2 * t.size)
            assertTrue("$name Zeile bei 200 % hat Luft", t.atLargeLine > t.atLargeSize)
        }
        // Nicht linear: Die grossen Stile wachsen weniger als die kleinen.
        fun factor(n: String) = CeviType.all.getValue(n).let { it.atLargeSize.toFloat() / it.size }
        assertTrue(factor("display") < factor("caption"))
    }

    @Test
    fun dockLabelGrowsOnlyUpTo16() {
        assertEquals(16, CeviType.dockLabel.atLargeSize)
        assertEquals(12f, dockLabelSize(12f), 0f)
        assertEquals(14f, dockLabelSize(14f), 0f)
        assertEquals(16f, dockLabelSize(16f), 0f)
        assertEquals(16f, dockLabelSize(24f), 0f) // 200 % ohne Deckel wären es 24
    }

    // ---- Abstände, Grössen, Ecken ----

    private fun dp(section: String): Map<String, Float> = tokens(section).associate {
        it.jsonObject.getValue("name").jsonPrimitive.content to it.jsonObject.getValue("value").jsonPrimitive.content.px()
    }

    private fun assertDp(expected: Float, actual: Dp, name: String) = assertEquals(name, expected, actual.value, 0f)

    @Test
    fun spacingSizesAndRadiiMatch() {
        val s = dp("spacing")
        assertDp(s.getValue("s1"), Spacing.s1, "s1")
        assertDp(s.getValue("s2"), Spacing.s2, "s2")
        assertDp(s.getValue("s3"), Spacing.s3, "s3")
        assertDp(s.getValue("s4"), Spacing.s4, "s4")
        assertDp(s.getValue("s5"), Spacing.s5, "s5")
        assertDp(s.getValue("s6"), Spacing.s6, "s6")
        assertDp(s.getValue("s8"), Spacing.s8, "s8")
        val z = dp("size")
        assertDp(z.getValue("touch-target"), Sizes.touchTarget, "touch-target")
        assertDp(z.getValue("icon"), Sizes.icon, "icon")
        assertDp(z.getValue("dock"), Sizes.dock, "dock")
        assertDp(z.getValue("button"), Sizes.button, "button")
        assertDp(z.getValue("text-field"), Sizes.textField, "text-field")
        assertDp(z.getValue("content-max"), Sizes.contentMaxWidth, "content-max")
        val r = dp("radius")
        assertDp(r.getValue("radius-sm"), Radius.sm, "radius-sm")
        assertDp(r.getValue("radius-md"), Radius.md, "radius-md")
        assertDp(r.getValue("radius-lg"), Radius.lg, "radius-lg")
        assertDp(r.getValue("radius-xl"), Radius.xl, "radius-xl")
        assertTrue(abs(r.getValue("radius-pill")) >= 999f)
    }
}

package io.github.sorry4nothing.cevios.auth

import androidx.annotation.StringRes
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.ui.theme.Appearance

/**
 * Nach «Bild entfernen»: das Bild von vorher, damit «Rückgängig» es wieder setzen kann. `previous` ist `null`, wenn es sich nicht
 * sichern liess; dann steht der Hinweis ohne «Rückgängig». Nur im Arbeitsspeicher, nie auf dem Gerät.
 */
class ImageRemoved(val previous: ByteArray?)

/** Der Text zu einem Fehlschlag beim Profilbild: 413 und 415 haben einen eigenen Satz, alles andere den der Art. */
@StringRes
fun imageErrorText(failure: ApiResult.Failure): Int = when (failure.status) {
    413 -> R.string.error_image_too_large
    415 -> R.string.error_image_format
    else -> failure.error.text
}

/** «Lia», «Lia und Noe», «Lia, Noe und Mia»: Namen für einen Satz, leere Namen fallen weg. */
fun joinNames(names: List<String>, and: String): String {
    val clean = names.map(String::trim).filter(String::isNotEmpty)
    return when (clean.size) {
        0 -> ""
        1 -> clean[0]
        else -> clean.dropLast(1).joinToString(", ") + " $and " + clean.last()
    }
}

/** Das Wort zur Wahl der Darstellung, für die Zeile im Profil und die Seite «Darstellung». */
@StringRes
fun appearanceText(appearance: Appearance): Int = when (appearance) {
    Appearance.System -> R.string.appearance_system
    Appearance.Dark -> R.string.appearance_dark
    Appearance.Light -> R.string.appearance_light
}

/** Der Satz unter dem Wort auf der Seite «Darstellung». */
@StringRes
fun appearanceHint(appearance: Appearance): Int = when (appearance) {
    Appearance.System -> R.string.appearance_system_hint
    Appearance.Dark -> R.string.appearance_dark_hint
    Appearance.Light -> R.string.appearance_light_hint
}

/** Der Zweittext der Zeile «Mitteilungen» im Profil: was die Schalter betreffen. Das Lager nennt sie nur, wer eines hat. */
@StringRes
fun notificationsSummary(hasCamp: Boolean): Int = if (hasCamp) R.string.profile_notifications_sub_camp else R.string.profile_notifications_sub

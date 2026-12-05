package io.github.sorry4nothing.cevios.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.compositionLocalOf
import androidx.core.net.toUri
import io.github.sorry4nothing.cevios.net.Maintenance

/**
 * Was die Zustandsseiten ([ErrorState]) von aussen brauchen, ohne dass jede der gut sechzig Stellen es durchreicht: die Wartung, die
 * der Server zuletzt gemeldet hat, der Weg in den Play Store und der Weg zur Warteschlange des Lagers.
 */
val LocalMaintenance = compositionLocalOf<Maintenance?> { null }

/** Öffnet die Seite der App im Play Store («Im Play Store öffnen»); der Wurzelbildschirm setzt es. */
val LocalOpenStore = compositionLocalOf<(() -> Unit)?> { null }

/** Öffnet die Warteschlange des Lagers; nur im Lager gesetzt (Board U4: «Warteschlange ansehen»). */
val LocalOpenQueue = compositionLocalOf<(() -> Unit)?> { null }

/** Die Adresse der App im Play Store: zuerst die Store-App (`market://`), sonst die Webseite. */
fun playStoreUris(packageName: String): List<String> = listOf(
    "market://details?id=$packageName",
    "https://play.google.com/store/apps/details?id=$packageName",
)

/** Öffnet den Play Store; gibt es weder Store-App noch Browser, passiert nichts. */
fun openPlayStore(context: Context) {
    for (uri in playStoreUris(context.packageName)) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (e: ActivityNotFoundException) {
            // nächste Adresse
        }
    }
}

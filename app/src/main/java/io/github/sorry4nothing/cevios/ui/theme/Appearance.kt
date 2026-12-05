package io.github.sorry4nothing.cevios.ui.theme

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration

/** Einstellung «Darstellung» (Board PR9): «Wie das Telefon» (Standard), «Dunkel», «Hell». */
enum class Appearance(val key: String, internal val nightMode: Int?) {
    System("system", null),
    Dark("dark", Configuration.UI_MODE_NIGHT_YES),
    Light("light", Configuration.UI_MODE_NIGHT_NO);

    /** Dunkel oder hell: bei [System] gilt, was das Telefon meldet. */
    fun isDark(systemDark: Boolean): Boolean = when (this) {
        System -> systemDark
        Dark -> true
        Light -> false
    }

    companion object {
        /** Unbekannte oder fehlende Werte gelten als [System]. */
        fun fromKey(key: String?): Appearance = entries.firstOrNull { it.key == key } ?: System
    }
}

/**
 * Die gewählte Darstellung, in den Einstellungen der App gespeichert (kein Personenbezug, keine Lagerdaten).
 * Sie wird synchron gelesen, denn der Start braucht sie vor dem ersten Bild.
 */
class AppearanceStore(private val prefs: SharedPreferences) {
    constructor(context: Context) : this(context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE))

    fun read(): Appearance = Appearance.fromKey(prefs.getString(KEY, null))

    fun write(appearance: Appearance) {
        prefs.edit().putString(KEY, appearance.key).apply()
    }

    private companion object {
        const val FILE = "darstellung"
        const val KEY = "appearance"
    }
}

/**
 * Für `attachBaseContext` einer Activity, vor `super`: Bei «Dunkel» oder «Hell» gilt für diese Activity die gewählte
 * Nacht-Einstellung. Fenster, `values-night` und Compose (`isSystemInDarkTheme`) folgen ihr von der ersten Zeichnung an.
 * Das Splash des Systems (Android 12+) zeigt bis dahin noch die Farbe des Telefons.
 */
fun Activity.applyAppearance(base: Context) {
    val night = AppearanceStore(base).read().nightMode ?: return
    applyOverrideConfiguration(Configuration().apply { uiMode = night })
}

/** Speichert die Wahl und baut die Activity neu auf: Der Wechsel gilt sofort, ohne Neustart der App. */
fun Activity.changeAppearance(appearance: Appearance) {
    val store = AppearanceStore(this)
    if (store.read() == appearance) return
    store.write(appearance)
    recreate()
}

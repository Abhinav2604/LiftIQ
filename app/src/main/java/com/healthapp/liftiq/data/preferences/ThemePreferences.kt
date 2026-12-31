package com.healthapp.liftiq.data.preferences

import android.content.Context
import com.healthapp.liftiq.ui.theme.LiftIqPalette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface ThemePreferenceStore {
    val selectedPalette: StateFlow<LiftIqPalette>
    fun setPalette(palette: LiftIqPalette)
}

class SharedPreferencesThemeStore(context: Context) : ThemePreferenceStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _selectedPalette = MutableStateFlow(
        LiftIqPalette.fromId(prefs.getString(KEY_SELECTED_PALETTE, null))
    )
    override val selectedPalette: StateFlow<LiftIqPalette> = _selectedPalette.asStateFlow()

    override fun setPalette(palette: LiftIqPalette) {
        _selectedPalette.value = palette
        prefs.edit().putString(KEY_SELECTED_PALETTE, palette.id).apply()
    }

    private companion object {
        const val PREFS_NAME = "liftiq_ui_prefs"
        const val KEY_SELECTED_PALETTE = "selected_palette"
    }
}

class InMemoryThemePreferenceStore(
    initial: LiftIqPalette = LiftIqPalette.VOLT_LIME
) : ThemePreferenceStore {
    private val _selectedPalette = MutableStateFlow(initial)
    override val selectedPalette: StateFlow<LiftIqPalette> = _selectedPalette.asStateFlow()

    override fun setPalette(palette: LiftIqPalette) {
        _selectedPalette.value = palette
    }
}

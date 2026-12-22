package com.solo4.calendarreminder.calendar.di.modules.settings

import com.solo4.calendarreminder.calendar.presentation.settings.SettingsComponent
import com.solo4.calendarreminder.calendar.presentation.settings.content.SettingsViewModel
import org.koin.dsl.module

val settingsModule = module {
    scope<SettingsComponent> {
        scoped { SettingsViewModel(get(), get(), get(), get(), get()) }
    }
}

package com.ultratv.tv.nativeapp.ui.components

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ultratv.tv.nativeapp.data.db.RecordingDao
import com.ultratv.tv.nativeapp.data.repo.ProviderRepository
import com.ultratv.tv.nativeapp.nav.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Avisos do menu lateral: gravações em curso e se há bibliotecas para mostrar. */
@HiltViewModel
class RailBadgesViewModel @Inject constructor(
    providers: ProviderRepository,
    recordings: RecordingDao,
    profiles: com.ultratv.tv.nativeapp.data.profile.ProfileRepository,
) : ViewModel() {
    /** Au moins une source Jellyfin, Emby, Plex ou NAS : l'entrée « Mes bibliothèques » apparaît dans le menu. */
    val hasLibraries: StateFlow<Boolean> = combine(providers.observeProviders(), profiles.currentSources) { ps, names ->
        hasLibrarySource(com.ultratv.tv.nativeapp.data.profile.ProfileSourcesRules.visible(ps, names).map { it.kind })
    }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val recording: StateFlow<Int> = recordings.observeRunningCount().distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
}

/** Texte de repère d'une entrée du menu ouvert (pur, testé) : null = rien à droite du libellé. */
internal fun railBadge(route: String, recording: Int, runningLabel: (Int) -> String): String? =
    if (route == Routes.MY_SPACE && recording > 0) runningLabel(recording) else null

/** Pastille d'accent sur l'icône (menu replié) : enregistrement en cours. */
internal fun railDot(route: String, recording: Int): Boolean = route == Routes.MY_SPACE && recording > 0

/** Vrai si l'une des sources est un serveur multimédia (Jellyfin, Emby, Plex) ou un partage NAS. */
internal fun hasLibrarySource(kinds: List<String>): Boolean =
    kinds.any { com.ultratv.tv.nativeapp.data.mediaserver.MediaServer.isMediaKind(it) || com.ultratv.tv.nativeapp.data.nas.Nas.isNasKind(it) }

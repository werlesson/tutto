package com.ultratv.tv.nativeapp.ui.player.subtitles

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ultratv.tv.nativeapp.data.prefs.LanguagePrefs
import com.ultratv.tv.nativeapp.data.prefs.SubtitlePrefsStore
import com.ultratv.tv.nativeapp.data.prefs.SubtitleSettings
import com.ultratv.tv.nativeapp.data.db.EpisodeDao
import com.ultratv.tv.nativeapp.data.db.MovieDao
import com.ultratv.tv.nativeapp.data.db.SeriesDao
import com.ultratv.tv.nativeapp.data.repo.PlaybackContext
import com.ultratv.tv.nativeapp.data.repo.TitleCleaner
import com.ultratv.tv.nativeapp.data.prefs.UserPreferencesStore
import com.ultratv.tv.nativeapp.data.subtitles.HomeCodeException
import com.ultratv.tv.nativeapp.data.subtitles.OpenSubtitlesClient
import com.ultratv.tv.nativeapp.data.subtitles.SrtShift
import com.ultratv.tv.nativeapp.data.subtitles.SubtitleDownload
import com.ultratv.tv.nativeapp.data.subtitles.SubtitleQuery
import com.ultratv.tv.nativeapp.data.subtitles.SubtitleHit
import com.ultratv.tv.nativeapp.data.subtitles.SubtitleStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject

/** Legendas do player: aparência e idiomas guardados, busca no OpenSubtitles e acerto do tempo da legenda baixada. */
@HiltViewModel
class SubtitleViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val store: SubtitlePrefsStore,
    private val client: OpenSubtitlesClient,
    private val movies: MovieDao,
    private val series: SeriesDao,
    private val episodes: EpisodeDao,
    private val prefs: UserPreferencesStore,
) : ViewModel() {
    private val _settings = MutableStateFlow(SubtitleSettings())
    val settings: StateFlow<SubtitleSettings> = _settings
    private var loaded = false

    /** Valeurs courantes (lues par la session au démarrage du moteur). */
    val current: SubtitleSettings get() = _settings.value

    /** À attendre avant de lancer le moteur : sinon le premier démarrage ignorerait les réglages enregistrés. */
    suspend fun ensureLoaded() { if (!loaded) { _settings.value = store.flow.first(); loaded = true } }

    fun setStyle(s: SubtitleStyle) { _settings.value = _settings.value.copy(style = s); viewModelScope.launch { store.saveStyle(s) } }
    /** Mémorise le dernier choix (piste choisie = on, « Désactivés » = off) pour la prochaine lecture. */
    fun setAutoOn(on: Boolean) { if (_settings.value.autoOn == on) return; _settings.value = _settings.value.copy(autoOn = on); viewModelScope.launch { store.saveAutoOn(on) } }
    fun setLanguages(l: LanguagePrefs) { _settings.value = _settings.value.copy(languages = l); viewModelScope.launch { store.saveLanguages(l) } }

    private val _online = MutableStateFlow(OnlineSubs())
    val online: StateFlow<OnlineSubs> = _online
    private val _onlineAvailable = MutableStateFlow(false)
    val onlineAvailable: StateFlow<Boolean> = _onlineAvailable

    fun refreshOnline() { _onlineAvailable.value = client.isAvailable() }

    /** Procura a legenda do que está tocando. Sem idioma escolhido, vale [appLang]. */
    fun search(item: PlaybackContext.Item, appLang: String) {
        _online.value = OnlineSubs()
        viewModelScope.launch {
            val langs = _settings.value.languages.text.filter { it.length == 2 }.take(6).ifEmpty { listOf(appLang) }
            _online.value = try { OnlineSubs(client.search(queryOf(item), langs)) } catch (e: HomeCodeException) { OnlineSubs(emptyList(), needsCode = true) } catch (e: IOException) { OnlineSubs(emptyList(), failed = true) }
            refreshOnline()
        }
    }

    /** Guarda o código da casa e refaz a busca. */
    fun saveCode(code: String, item: PlaybackContext.Item, appLang: String) { viewModelScope.launch { prefs.setHomeCode(code); search(item, appLang) } }
    fun askCode() { _online.value = OnlineSubs(emptyList(), needsCode = true) }

    private suspend fun queryOf(item: PlaybackContext.Item): SubtitleQuery {
        if (item.kind == "EPISODE") {
            val e = episodes.byRemoteId(item.providerId, item.remoteId)
            val s = e?.let { series.byId(it.seriesId) }
            if (e != null && s != null) return SubtitleQuery(TitleCleaner.clean(s.name).title, season = e.season, episode = e.episode)
        }
        val m = movies.byRemoteId(item.providerId, item.remoteId)
        val c = TitleCleaner.clean(m?.name ?: item.title)
        return SubtitleQuery(c.title, m?.year ?: c.year)
    }

    private val _external = MutableStateFlow<ExternalSub?>(null)
    /** Legenda baixada em uso, para poder acertar o tempo dela. */
    val external: StateFlow<ExternalSub?> = _external

    suspend fun download(hit: SubtitleHit, item: PlaybackContext.Item): SubtitleDownload =
        client.download(hit, dir).also { if (it is SubtitleDownload.Ok) _external.value = ExternalSub(it.file, item.remoteId) }

    fun shiftExternal(step: Int) { _external.value = _external.value?.let { it.copy(delayMs = (it.delayMs + step * SrtShift.STEP_MS).coerceIn(-SrtShift.MAX_MS, SrtShift.MAX_MS)) } }

    /** Arquivo com o tempo acertado, pronto para o player. */
    suspend fun shiftedFile(e: ExternalSub): String? = withContext(Dispatchers.IO) {
        runCatching { File(dir, "${e.file.nameWithoutExtension}_ajustada.srt").also { it.writeText(SrtShift.shift(e.file.readText(), e.delayMs)) }.absolutePath }.getOrNull()
    }

    private val dir get() = File(ctx.cacheDir, "subtitles")
}

/** Resultado da busca: [hits] null = procurando; [failed] = o serviço não respondeu. */
data class OnlineSubs(val hits: List<SubtitleHit>? = null, val failed: Boolean = false, val needsCode: Boolean = false)

/** [remoteId]: de qual filme ou episódio é a legenda. */
data class ExternalSub(val file: File, val remoteId: String, val delayMs: Int = 0)

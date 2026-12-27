package com.ultratv.tv.nativeapp.app

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.ultratv.tv.nativeapp.MainActivity
import com.ultratv.tv.nativeapp.StartupNav
import com.ultratv.tv.nativeapp.UltraTvApp
import com.ultratv.tv.nativeapp.data.db.CategoryEntity
import com.ultratv.tv.nativeapp.data.db.ChannelEntity
import com.ultratv.tv.nativeapp.data.db.EpgEntity
import com.ultratv.tv.nativeapp.data.db.FavoriteEntity
import com.ultratv.tv.nativeapp.data.db.MovieEntity
import com.ultratv.tv.nativeapp.data.db.ProviderEntity
import com.ultratv.tv.nativeapp.data.db.RecordingEntity
import com.ultratv.tv.nativeapp.data.db.SeriesEntity
import com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity
import com.ultratv.tv.nativeapp.di.DatabaseModule
import com.ultratv.tv.nativeapp.nav.Routes
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.time.Duration

/**
 * O app INTEIRO (MainActivity, banco, telas reais) com uma lista fictícia, percorrido como na TV: abre cada tela, espera
 * os dados e guarda a foto em `build/outputs/ui-v2/app-*-tv-pt.png`. Pega o que o teste de uma tela sozinha não pega:
 * travamento ao abrir, consulta errada, tela vazia.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-land-television-xhdpi")
@org.junit.FixMethodOrder(org.junit.runners.MethodSorters.NAME_ASCENDING)
class AppInteiroTest {
    @get:Rule val rule = createEmptyComposeRule()

    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val out = File("build/outputs/ui-v2").also { it.mkdirs() }
    private lateinit var cena: ActivityScenario<MainActivity>
    private val min = 60_000L

    /** Faz passar o tempo da interface, do Android e (de verdade) das consultas ao banco em segundo plano. */
    private fun anda(ms: Long) {
        var t = 0L
        while (t < ms) {
            rule.mainClock.advanceTimeBy(48)
            ShadowLooper.idleMainLooper(48, java.util.concurrent.TimeUnit.MILLISECONDS)
            Thread.sleep(6)
            t += 48
        }
    }

    private fun tecla(codigo: Int, vezes: Int = 1) = repeat(vezes) {
        cena.onActivity { a ->
            val t = SystemClock.uptimeMillis()
            a.dispatchKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, codigo, 0))
            a.dispatchKeyEvent(KeyEvent(t, t + 40, KeyEvent.ACTION_UP, codigo, 0))
        }
        anda(400)
    }

    private fun foto(nome: String) {
        val raizes = rule.onAllNodes(isRoot())
        val n = raizes.fetchSemanticsNodes(atLeastOneRootRequired = false).size
        println("TELA|$nome|raizes=$n")
        val bmp = raizes[0].captureToImage().asAndroidBitmap()
        File(out, "app-$nome-tv-pt.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun vai(rota: String, ms: Long = 2_500) {
        StartupNav.pendingRoute.value = rota
        anda(ms)
    }

    private fun lista(emissoras: Boolean = false) {
        val agora = System.currentTimeMillis()
        // O app também abre o banco ao iniciar: se os dois abrirem no mesmo instante, um espera o outro.
        val db = (1..20).firstNotNullOf { n ->
            val d = DatabaseModule.provideDb(ctx)
            runCatching { runBlocking(kotlinx.coroutines.Dispatchers.IO) { d.openHelper.writableDatabase }; d }.getOrElse { e -> if (n == 20) throw e; runCatching { d.close() }; Thread.sleep(250); null }
        }
        runBlocking(kotlinx.coroutines.Dispatchers.IO) {
            val pid = db.providerDao().upsert(
                ProviderEntity(name = "Minha lista", kind = "XTREAM", baseUrl = "http://lista-ficticia.invalid:8080", username = "teste", password = "teste",
                    lastLiveSyncAt = agora, lastVodSyncAt = agora, lastSeriesSyncAt = agora, lastEpgSyncAt = agora),
            )
            db.categoryDao().upsertAll(
                listOf("Esportes", "Abertos", "Notícias", "Infantil").mapIndexed { i, n -> CategoryEntity(providerId = pid, kind = "LIVE", remoteId = "l$i", name = n) } +
                    listOf("Lançamentos", "Ação", "Comédia", "Família").mapIndexed { i, n -> CategoryEntity(providerId = pid, kind = "MOVIE", remoteId = "m$i", name = n) } +
                    listOf("Drama", "Suspense", "Animação").mapIndexed { i, n -> CategoryEntity(providerId = pid, kind = "SERIES", remoteId = "s$i", name = n) },
            )
            val canais = listOf("Arena 1 FHD" to "l0", "Arena 2 HD" to "l0", "Canal da Praia HD" to "l1", "TV Serra" to "l1", "Notícias 24h HD" to "l2", "Jornal Já" to "l2", "Turminha" to "l3", "Lua Kids" to "l3")
            db.channelDao().upsertAll(canais.mapIndexed { i, (n, c) ->
                ChannelEntity(providerId = pid, remoteId = "${100 + i}", name = n, logo = null, categoryId = c, streamUrl = "http://lista-ficticia.invalid/$i.ts", num = i + 1, seq = i + 1,
                    catchupSource = if (i < 4) "http://lista-ficticia.invalid/replay/$i/\${start}/\${duration}" else null, catchupDays = if (i < 4) 7 else 0)
            })
            val ids = db.query("SELECT id FROM channel ORDER BY num", null).use { c -> buildList { while (c.moveToNext()) add(c.getLong(0)) } }
            val nomes = listOf("Azul x Verde", "Mesa-redonda", "Jornal da noite", "Cinema: O Farol", "Documentário: Oceanos", "Programa da tarde", "Desenhos", "Boletim do tempo")
            db.epgDao().upsertAll(ids.flatMapIndexed { c, id ->
                (-30..12).map { k ->
                    val ini = agora / (30 * min) * (30 * min) + (k * 60L - 20) * min
                    EpgEntity(channelId = id, title = nomes[(c + k + 40) % nomes.size], description = "Com transmissão completa e comentários da equipe, do começo ao fim.", startMs = ini, endMs = ini + 60 * min)
                }
            })
            val filmes = listOf("Órbita Baixa", "O Farol do Norte", "Maré Alta", "Cidade de Vidro", "A Última Safra", "Vento Sul", "Rua Sete", "Noite de Feira", "O Relojoeiro", "Dois Irmãos e um Barco", "Serra Acima", "Quase Verão")
            db.movieDao().upsertAll(filmes.mapIndexed { i, n ->
                MovieEntity(providerId = pid, remoteId = "${500 + i}", name = n, poster = null, categoryId = "m${i % 4}", streamUrl = "http://lista-ficticia.invalid/f$i.mp4", container = "mp4", year = 2012 + i, rating = 6.0 + (i % 5) * 0.6,
                    plot = "Uma história de encontro e coragem em uma pequena cidade do litoral.", genre = "Drama, Aventura", cast = "Nora Valim, Tomás Reis, Ana Quil", duration = "01:4$i:00".take(8))
            })
            db.seriesDao().upsertAll(listOf("Os Faroleiros", "Linha 9", "Casa Aberta", "O Arquivo", "Marés", "Quintal").mapIndexed { i, n ->
                SeriesEntity(providerId = pid, remoteId = "${700 + i}", name = n, poster = null, categoryId = "s${i % 3}", year = 2018 + i, rating = 7.0 + i * 0.2, plot = "Em uma ilha isolada, três faroleiros descobrem que o farol guia mais do que barcos.", genre = "Drama", cast = "Mara Alvim, Ian Queiroz")
            })
            for (r in listOf("100", "102")) db.favoriteDao().add(FavoriteEntity(pid, "LIVE", r))
            for (r in listOf("500", "503")) db.favoriteDao().add(FavoriteEntity(pid, "MOVIE", r))
            db.watchHistoryDao().upsert(WatchHistoryEntity(pid, "LIVE", "100", "Arena 1", null, "http://lista-ficticia.invalid/0.ts", watchedAt = agora - 10 * min))
            db.watchHistoryDao().upsert(WatchHistoryEntity(pid, "MOVIE", "500", "Órbita Baixa", null, "http://lista-ficticia.invalid/f0.mp4", positionMs = 31 * min, durationMs = 126 * min, watchedAt = agora - 90 * min))
            fun grav(t: String, st: String, b: Long, tot: Long, ini: Long = 0) = RecordingEntity(providerId = pid, kind = "LIVE", remoteId = t, title = t, sourceUrl = "http://lista-ficticia.invalid/0.ts", filePath = "/tmp/$t.ts", status = st, downloadedBytes = b, totalBytes = tot,
                channelName = "Arena 1", scheduledStartMs = ini, scheduledEndMs = if (ini > 0) ini + 120 * min else 0, completedAt = if (st == "done") agora - 600 * min else null)
            db.recordingDao().upsert(grav("Azul x Verde", "running", 850_000_000, 0, agora - 20 * min))
            db.recordingDao().upsert(grav("Mesa-redonda", "scheduled", 0, 0, agora + 300 * min))
            db.recordingDao().upsert(grav("Jornal da noite", "done", 1_900_000_000, 1_900_000_000))
            db.recordingDao().upsert(grav("Cinema: O Farol", "failed", 120_000_000, 0))
            if (emissoras) emissoras(db, pid, agora)
        }
        db.close()
    }

    /** Emissoras repetidas em FHD e HD, e o « Altas Horas » de 24 horas em Belém, como na lista do dono. */
    private suspend fun emissoras(db: com.ultratv.tv.nativeapp.data.db.UltraDb, pid: Long, agora: Long) {
        db.categoryDao().upsertAll(listOf(CategoryEntity(providerId = pid, kind = "LIVE", remoteId = "l9", name = "Canais | Sbts Regionais")))
        val nomes = listOf("SBT AMAPA HD", "SBT BAGE HD", "SBT BAHIA FHD", "SBT BAHIA HD", "SBT BELEM FHD", "SBT BELEM HD", "SBT CUIABA HD", "SBT GOIAS HD", "SBT NATAL HD", "SBT RECIFE HD", "SBT VERDES MARES FHD", "SBT VERDES MARES HD")
        db.channelDao().upsertAll(nomes.mapIndexed { i, n -> ChannelEntity(providerId = pid, remoteId = "${900 + i}", name = n, logo = null, categoryId = "l9", streamUrl = "http://lista-ficticia.invalid/r$i.ts", num = 50 + i, seq = i + 1) })
        db.epgDao().upsertAll(nomes.indices.flatMap { i ->
            val id = db.channelDao().byRemoteId(pid, "${900 + i}")!!.id
            if ("BELEM" in nomes[i]) listOf(EpgEntity(channelId = id, title = "Programa de ontem", description = null, startMs = agora - 14 * 60 * min, endMs = agora + 10 * 60 * min))
            else (0..3).map { k -> EpgEntity(channelId = id, title = listOf("Sessão da Tarde", "Jornal", "Novela", "Filme")[k], description = null, startMs = agora + (k * 110L - 4) * min, endMs = agora + (k * 110L + 106) * min) }
        })
    }

    private fun abre(comLista: Boolean, emissoras: Boolean = false) {
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        // O aparelho é uma TV: sem isto o app abre o layout de celular.
        org.robolectric.Shadows.shadowOf(ctx.packageManager).setSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK, true)
        // Com internet: sem isto o app mostra a faixa « Sem conexão » em todas as telas.
        val cm = ctx.getSystemService(android.net.ConnectivityManager::class.java)
        val caps = org.robolectric.shadows.ShadowNetworkCapabilities.newInstance()
        for (c in listOf(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET, android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)) org.robolectric.Shadows.shadowOf(caps).addCapability(c)
        cm.activeNetwork?.let { org.robolectric.Shadows.shadowOf(cm).setNetworkCapabilities(it, caps) }
        runBlocking { (ctx as UltraTvApp).prefsStore.get().setLanguage("pt-BR") }
        // A prévia de vídeo vem ligada, mas aqui não há decodificador: as fotos mostram o quadro com a marca do canal.
        ctx.getSharedPreferences("live_preview", Context.MODE_PRIVATE).edit().putString("mode", "off").apply()
        if (emissoras) ctx.getSharedPreferences("direct_state", Context.MODE_PRIVATE).edit().putString("last", "l9").putString("region", "CE").commit()
        if (comLista) { lista(emissoras); runBlocking { (ctx as UltraTvApp).prefsStore.get().markOnboardingSeen() } }
        rule.mainClock.autoAdvance = false
        cena = ActivityScenario.launch(Intent(ctx, MainActivity::class.java))
        anda(6_000)
    }

    /** O relógio das teclas é um objeto só para todos os testes: devolvido a zero, senão a tela seguinte acha que já houve toque. */
    @org.junit.After fun limpaTeclas() { com.ultratv.tv.nativeapp.ui.common.InputClock.lastKeyMs = 0L }

    @Test fun b_percorreAsTelas() {
        abre(comLista = true)
        val erros = mutableListOf<String>()
        fun tela(nome: String, bloco: () -> Unit) {
            runCatching { bloco(); foto(nome) }.onFailure { erros += "$nome: $it"; println("TELA|$nome|ERRO"); it.printStackTrace(System.out) }
        }
        tela("inicio") { anda(1_500) }
        tela("continuar-menu") { tecla(KeyEvent.KEYCODE_DPAD_DOWN, 2); tecla(KeyEvent.KEYCODE_MENU); anda(600) }
        tecla(KeyEvent.KEYCODE_BACK)
        tela("ao-vivo") { vai(Routes.LIVE) }
        tela("guia") { vai(Routes.GUIDE, 3_500) }
        tela("filmes") { vai(Routes.MOVIES) }
        tela("filme") { vai(Routes.movieDetail(1)) }
        tela("series") { vai(Routes.SERIES) }
        tela("meu-espaco") { vai(Routes.MY_SPACE) }
        tela("esportes") { vai(Routes.SPORT) }
        tela("busca") { vai(Routes.SEARCH) }
        tela("busca-resultado") { StartupNav.debugQuery.value = "far"; anda(3_000) }
        tela("replay") { vai(Routes.REPLAY) }
        tela("gravacoes") { vai(Routes.RECORDINGS) }
        tela("favoritos") { vai(Routes.FAVORITES) }
        tela("downloads") { vai(Routes.DOWNLOADS) }
        tela("ajustes") { vai(Routes.SETTINGS) }
        tela("ajustes-aparencia") { StartupNav.debugRub.value = 2; anda(2_000) }
        for ((i, n) in listOf(1 to "lista", 3 to "assistir", 4 to "esportes", 5 to "familia", 6 to "aparelho", 7 to "avancado")) tela("ajustes-$n") { StartupNav.debugRub.value = i; anda(2_000) }
        tela("ajustes-memoria") { vai("settings-memory") }
        tela("ajustes-sobre") { vai("settings-about") }
        tela("ajustes-categorias") { vai("categories") }
        tela("menu-aberto") { vai(Routes.HOME); tecla(KeyEvent.KEYCODE_DPAD_LEFT); anda(800) }
        cena.close()
        assertTrue(erros.joinToString("\n"), erros.isEmpty())
    }

    /** Configurações: uma tarefa de Principais leva à seção certa, com o foco nela; uma página volta para a linha que a abriu. */
    @Test fun d_configuracoes() {
        abre(comLista = true)
        fun textos(n: androidx.compose.ui.semantics.SemanticsNode): List<String> = n.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Text) { emptyList() }.map { it.text } + n.children.flatMap { textos(it) }
        fun foco() = rule.onAllNodes(androidx.compose.ui.test.isFocused()).fetchSemanticsNodes(false).flatMap { textos(it) }
        fun voltar() { cena.onActivity { a -> for (k in listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) a.dispatchKeyEvent(KeyEvent(k, KeyEvent.KEYCODE_BACK)) }; anda(2_500) }
        fun ate(alvo: String) { repeat(20) { if (alvo in foco()) return; tecla(KeyEvent.KEYCODE_DPAD_DOWN) }; throw AssertionError("não chegou a $alvo, foco em ${foco()}") }
        vai(Routes.SETTINGS)
        assertTrue("abre em Principais : ${foco()}", "Principais" in foco())
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        assertTrue("primeira tarefa : ${foco()}", "Está travando?" in foco())
        fun naTela(s: String) = rule.onAllNodes(androidx.compose.ui.test.hasText(s), useUnmergedTree = true).fetchSemanticsNodes(false).isNotEmpty()
        assertTrue("o painel traz o botão", naTela("Começar o teste"))
        // Direita entra no painel ; a tela que o botão abre volta para a linha.
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT); assertTrue("no painel : ${foco()}", "Começar o teste" in foco())
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT); tecla(KeyEvent.KEYCODE_DPAD_UP); tecla(KeyEvent.KEYCODE_DPAD_DOWN)
        assertTrue("o foco não escapa do painel : ${foco()}", "Começar o teste" in foco())
        tecla(KeyEvent.KEYCODE_DPAD_CENTER); anda(2_500)
        assertTrue("abriu o teste de conexão", "Está travando?" !in foco() && !naTela("Principais"))
        voltar(); assertTrue("volta à linha : ${foco()}", "Está travando?" in foco())
        // Tamanho da letra : Voltar não muda nada, OK muda e devolve o foco.
        ate("Tamanho da letra"); tecla(KeyEvent.KEYCODE_DPAD_CENTER); assertTrue("na escolha atual : ${foco()}", "Normal" in foco())
        tecla(KeyEvent.KEYCODE_DPAD_DOWN); assertTrue("${foco()}", "Grande" in foco()); foto("painel-letra")
        voltar(); assertTrue("${foco()}", "Tamanho da letra" in foco())
        assertEquals(1f, com.ultratv.tv.nativeapp.ui.design.Ux.textScale, 0.001f)
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT); tecla(KeyEvent.KEYCODE_DPAD_DOWN); tecla(KeyEvent.KEYCODE_DPAD_CENTER); anda(1_500)
        assertEquals(1.15f, com.ultratv.tv.nativeapp.ui.design.Ux.textScale, 0.001f)
        assertTrue("${foco()}", "Tamanho da letra" in foco())
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT); tecla(KeyEvent.KEYCODE_DPAD_UP); tecla(KeyEvent.KEYCODE_DPAD_CENTER); anda(1_500)
        assertEquals(1f, com.ultratv.tv.nativeapp.ui.design.Ux.textScale, 0.001f)
        // Esquerda sai do painel para a linha, e da linha para as seções.
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT); tecla(KeyEvent.KEYCODE_DPAD_LEFT); assertTrue("${foco()}", "Tamanho da letra" in foco())
        tecla(KeyEvent.KEYCODE_DPAD_LEFT); assertTrue("${foco()}", "Principais" in foco())
        tecla(KeyEvent.KEYCODE_DPAD_DOWN, 2); assertTrue("${foco()}", "Aparência" in foco())
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT); assertTrue("${foco()}", "Tema" in foco())
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT); tecla(KeyEvent.KEYCODE_DPAD_DOWN, 4); foto("painel-tema"); voltar()
        ate("Cor de destaque"); foto("painel-cor"); ate("Bordas da tela"); tecla(KeyEvent.KEYCODE_DPAD_RIGHT); tecla(KeyEvent.KEYCODE_DPAD_DOWN, 3); foto("painel-bordas"); voltar()
        // Uma janela aberta de dentro da seção devolve o foco à linha.
        tecla(KeyEvent.KEYCODE_DPAD_LEFT); tecla(KeyEvent.KEYCODE_DPAD_DOWN, 5); assertTrue("${foco()}", "Avançado" in foco())
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT); foto("painel-player")
        tecla(KeyEvent.KEYCODE_DPAD_LEFT); tecla(KeyEvent.KEYCODE_DPAD_UP, 7); tecla(KeyEvent.KEYCODE_DPAD_RIGHT)
        ate("Falta canal ou filme?"); foto("painel-falta")
        ate("Proteger as crianças"); foto("painel-criancas"); tecla(KeyEvent.KEYCODE_DPAD_CENTER); anda(800)
        assertTrue("vai para a família : ${foco()}", "Perfis e família" in foco())
        tecla(KeyEvent.KEYCODE_DPAD_DOWN); assertTrue("${foco()}", "Aparelho e backup" in foco())
        tecla(KeyEvent.KEYCODE_DPAD_RIGHT); ate("Memória e armazenamento"); tecla(KeyEvent.KEYCODE_DPAD_CENTER); anda(2_000)
        assertTrue("a página tem foco : ${foco()}", foco().isNotEmpty() && "Memória e armazenamento" !in foco())
        foto("ajustes-memoria-aberta")
        voltar()
        assertTrue("volta à mesma linha : ${foco()}", "Memória e armazenamento" in foco())
        // Quem vem de um erro da lista cai em Lista e canais.
        vai(Routes.HOME); StartupNav.openLists.value = true; vai(Routes.SETTINGS)
        assertTrue("cai na lista : ${foco()}", "Lista e canais" in foco())
        cena.close()
    }

    /** Abrir uma série de uma fileira de baixo e voltar : mesma capa em foco, à vista, com a fileira no lugar. */
    @Test fun c_voltarDaFichaNaoPerdeOLugar() {
        abre(comLista = true)
        fun foco(): androidx.compose.ui.geometry.Rect? = rule.onAllNodes(androidx.compose.ui.test.isFocused()).fetchSemanticsNodes(false).firstOrNull()?.let { androidx.compose.ui.geometry.Rect(it.positionInRoot, androidx.compose.ui.geometry.Size(it.size.width.toFloat(), it.size.height.toFloat())) }
        vai(Routes.SERIES)
        tecla(KeyEvent.KEYCODE_DPAD_DOWN, 2); tecla(KeyEvent.KEYCODE_DPAD_RIGHT); anda(1_500)
        val antes = foco(); foto("antes-da-ficha")
        tecla(KeyEvent.KEYCODE_DPAD_CENTER); anda(2_500)
        foto("ficha-da-serie")
        anda(35_000)   // tempo de assistir : as consultas da lista param e recomeçam na volta
        cena.onActivity { a -> for (k in listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) a.dispatchKeyEvent(KeyEvent(k, KeyEvent.KEYCODE_BACK)) }
        val passos = StringBuilder()
        repeat(40) { anda(48); passos.append(foco()?.let { "${it.left.toInt()},${it.top.toInt()} " } ?: "- ") }
        anda(1_500)
        val depois = foco(); foto("volta-da-ficha")
        println("TELA|volta|$antes|$depois|$passos")
        cena.close()
        assertTrue("antes $antes, depois $depois ; $passos", antes != null && depois != null && kotlin.math.abs(antes.top - depois.top) < 4f && kotlin.math.abs(antes.left - depois.left) < 4f)
        assertTrue("à vista : $depois", depois!!.top > 400f && depois.bottom < 1080f)
    }

    /** Lista enxuta com dados de verdade: a região abre a lista, um canal por linha, e o programa de 24 horas não aparece no ar. */
    @Test fun e_canaisUmPorLinha() {
        abre(comLista = true, emissoras = true)
        fun textos(n: androidx.compose.ui.semantics.SemanticsNode): List<String> = n.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Text) { emptyList() }.map { it.text } + n.children.flatMap { textos(it) }
        fun foco() = rule.onAllNodes(androidx.compose.ui.test.isFocused(), useUnmergedTree = true).fetchSemanticsNodes(false).flatMap { textos(it) }
        fun quantos(s: String) = rule.onAllNodes(androidx.compose.ui.test.hasText(s), useUnmergedTree = true).fetchSemanticsNodes(false).size
        try {
            vai(Routes.LIVE, 4_000)
            foto("emissoras")
            val inicio = foco()
            assertTrue("a região recebe o foco : $inicio", "CE" in inicio && "SBT VERDES MARES" in inicio)
            assertTrue("as duas qualidades : $inicio", "FHD" in inicio && "HD" in inicio)
            org.junit.Assert.assertEquals("Belém em uma linha só", 1, quantos("SBT BELEM"))
            org.junit.Assert.assertEquals("programa de 24 horas fora", 0, quantos("Programa de ontem"))
            org.junit.Assert.assertEquals("prefixo repetido fora", 0, quantos("Canais | Sbts Regionais"))
            tecla(KeyEvent.KEYCODE_DPAD_DOWN); assertTrue("depois da região : ${foco()}", "SBT AMAPA" in foco())
            tecla(KeyEvent.KEYCODE_DPAD_DOWN, 3); assertTrue("Bagé, Bahia, Belém : ${foco()}", "SBT BELEM" in foco())
            tecla(KeyEvent.KEYCODE_DPAD_DOWN); assertTrue("Belém HD não é outra linha : ${foco()}", "SBT CUIABA" in foco())
            foto("emissoras-andando")
        } finally {
            cena.close()
            ctx.getSharedPreferences("direct_state", Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test fun a_primeiraAbertura() {
        abre(comLista = false)
        foto("boas-vindas")
        tecla(KeyEvent.KEYCODE_DPAD_CENTER); anda(1_000)
        foto("escolha-da-lista")
        tecla(KeyEvent.KEYCODE_DPAD_CENTER); anda(1_000)
        foto("login")
        cena.close()
    }
}

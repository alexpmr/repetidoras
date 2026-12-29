package com.pt2vhf.repetidoras.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CoreTest {
    private fun rep(id: String, rx: Double, tx: Double, lat: Double, lon: Double, cidade: String, uf: String, sat: Boolean = false) =
        Repetidora(id, id.substringBefore('-'), rx, tx, sat, 40.0, 30.0, 100.0, lat, lon, cidade, uf)

    private val maceio = rep("PP7DD-000", 146.35, 146.95, -9.646278, -35.717706, "Maceió", "AL")
    private val brasilia = rep("PT2AA-000", 145.67, 146.27, -15.7939, -47.8828, "Brasília", "DF", sat = true)
    private val uhf = rep("PT2BB-000", 434.15, 439.15, -15.80, -47.90, "Brasília", "DF")

    @Test fun bandaPorFrequencia() {
        assertEquals(Banda.M2, Banda.de(147.36))
        assertEquals(Banda.CM70, Banda.de(439.15))
        assertEquals(Banda.M10, Banda.de(29.69))
        assertEquals(Banda.OUTRA, Banda.de(939.9))
    }

    @Test fun shiftDoPontoDeVistaDoRadioamador() {
        // Estação RX 147.96 / TX 147.36: escuta 147.36 e transmite 147.96 (+600 kHz)
        val r = rep("PP7RR-000", 147.96, 147.36, 0.0, 0.0, "", "")
        assertEquals(147.36, r.escuta, 1e-9)
        assertEquals("+600 kHz", formatarShift(r.shift))
        assertEquals("−600 kHz", formatarShift(maceio.shift))
        assertEquals("−5 MHz", formatarShift(uhf.shift))
        assertEquals("simplex", formatarShift(0.0))
    }

    @Test fun formatoDeFrequencia() {
        assertEquals("147.360", formatarMhz(147.36))
        assertEquals("434.025", formatarMhz(434.025))
        assertEquals("146.3125", formatarMhz(146.3125))
    }

    @Test fun distanciaERumo() {
        val km = Geo.distanciaKm(-15.7939, -47.8828, -9.646278, -35.717706)
        assertTrue("Brasília–Maceió ~1500 km: $km", km in 1450.0..1550.0)
        assertEquals("NE", Geo.pontoCardeal(Geo.rumoGraus(-15.7939, -47.8828, -9.646278, -35.717706)))
        assertEquals("N", Geo.pontoCardeal(359.0))
        assertEquals("O", Geo.pontoCardeal(270.0))
    }

    @Test fun locatorMaidenhead() {
        assertEquals("GH64be", Geo.locator(-15.7939, -47.8828))
    }

    @Test fun ordenaPorDistanciaEFiltra() {
        val base = listOf(maceio, brasilia, uhf)
        val aqui = Posicao(-15.79, -47.88)
        assertEquals(listOf(brasilia, uhf, maceio), filtrar(base, Filtro(), aqui).map { it.repetidora })
        assertEquals(listOf(uhf), filtrar(base, Filtro(bandas = setOf(Banda.CM70)), aqui).map { it.repetidora })
        assertEquals(2, filtrar(base, Filtro(raioKm = 50), aqui).size)
        assertEquals(listOf(maceio), filtrar(base, Filtro(texto = "maceio"), null).map { it.repetidora })
        assertEquals(listOf(uhf), filtrar(base, Filtro(texto = "439,1"), null).map { it.repetidora })
        // sem posição: ordem por UF
        assertEquals(listOf(maceio, brasilia, uhf), filtrar(base, Filtro(), null).map { it.repetidora })
    }

    @Test fun baseDoAppCarrega() {
        val arq = listOf(File("src/main/assets/repetidoras.json"), File("app/src/main/assets/repetidoras.json")).first { it.exists() }
        val base = BaseRepetidoras.ler(arq.readText())
        assertTrue(base.size > 1000)
        assertTrue(base.all { it.lat in -35.0..6.0 && it.lon in -75.0..-28.0 })
        // Complemento do CHIRP: tom de PT2AAT (146.95) e sem repetir a repetidora
        val aat = base.filter { it.indicativo == "PT2AAT" && it.escuta == 146.95 }
        assertEquals(1, aat.size)
        assertEquals(88.5, aat[0].tomHz!!, 1e-9)
        // A lista usa a chave como identificador: não pode repetir
        assertEquals(base.size, base.map { it.chave }.toSet().size)
    }

    @Test fun indicativo() {
        assertEquals("PT2VHF", Indicativo.normalizar(" pt2vhf-9 "))
        assertEquals("CT/PY2XYZ/P", Indicativo.normalizar("ct/py2xyz/p"))
        assertEquals(null, Indicativo.normalizar("NOCALL"))
        assertEquals(null, Indicativo.normalizar("ABC"))
        assertEquals(null, Indicativo.normalizar(""))
    }

    @Test fun filtroPorModo() {
        val dstar = uhf.copy(modo = "FM + D-STAR")
        assertEquals(listOf("FM", "D-STAR"), dstar.modos)
        val base = listOf(maceio, dstar)
        assertEquals(listOf(dstar), filtrar(base, Filtro(modos = setOf("D-STAR")), null).map { it.repetidora })
        assertEquals(emptyList<String>(), maceio.modos)
        // Sem modo informado conta como FM; FM + D-STAR aparece nos dois.
        assertEquals(listOf(maceio, dstar), filtrar(base, Filtro(modos = setOf("FM")), null).map { it.repetidora })
        assertEquals(emptyList<Repetidora>(), filtrar(base, Filtro(modos = setOf("DMR")), null).map { it.repetidora })
        assertEquals(listOf("C4FM"), uhf.copy(modo = "YSF").modos)
    }

    @Test fun filtroPorSituacao() {
        val agora = java.time.Instant.parse("2026-12-15T12:00:00Z")
        val noAr = maceio.copy(situacao = "no_ar", verificadaEm = "2026-12-10T10:00:00Z")
        val fora = brasilia.copy(situacao = "fora_do_ar", verificadaEm = "2026-12-14")
        val base = listOf(noAr, fora, uhf)
        assertEquals(3, filtrar(base, Filtro(), null, agora = agora).size)
        assertEquals(listOf(noAr), filtrar(base, Filtro(situacoes = setOf(FiltroSituacao.NO_AR)), null, agora = agora).map { it.repetidora })
        assertEquals(listOf(fora), filtrar(base, Filtro(situacoes = setOf(FiltroSituacao.DESLIGADAS)), null, agora = agora).map { it.repetidora })
    }

    @Test fun seloDeConfianca() {
        val agora = java.time.Instant.parse("2026-12-15T12:00:00Z")
        fun c(r: Repetidora) = Confiabilidade.calcular(r, agora)
        assertEquals(Selo.NUNCA_AFERIDA, c(uhf).selo)
        // Maioria recente, um voto por indicativo (o mais recente de cada um).
        val votos = listOf(
            Afericao("PT2AAA", true, "2026-12-10T10:00:00Z"),
            Afericao("PT2BBB", true, "2026-12-11T10:00:00Z"),
            Afericao("PT2CCC", false, "2026-12-14T10:00:00Z"),
            Afericao("PT2AAA", false, "2026-12-01T10:00:00Z"), // voto antigo do mesmo indicativo: não conta
        )
        val r = c(uhf.copy(afericoes = votos))
        assertEquals(Selo.CONFIRMADA, r.selo); assertEquals(2, r.noAr); assertEquals(1, r.fora)
        // Dez no ar em março e três fora ontem: vale a janela recente.
        val marco = (1..10).map { Afericao("PY$it", true, "2026-03-01") }
        val ontem = (1..3).map { Afericao("PU$it", false, "2026-12-14") }
        assertEquals(Selo.PROVAVELMENTE_FORA, c(uhf.copy(afericoes = marco + ontem)).selo)
        // Empate: decide a mais recente.
        val empate = listOf(Afericao("PT2AAA", false, "2026-12-01"), Afericao("PT2BBB", true, "2026-12-12"))
        assertEquals(Selo.CONFIRMADA, c(uhf.copy(afericoes = empate)).selo)
        // Só aferições antigas: sem confirmação recente.
        assertEquals(Selo.SEM_RECENTE, c(uhf.copy(afericoes = marco)).selo)
        // Licença vencida: provavelmente fora, mesmo confirmada.
        val vencida = c(uhf.copy(afericoes = votos, licencaValidade = "2026-12-01"))
        assertEquals(Selo.PROVAVELMENTE_FORA, vencida.selo); assertEquals(true, vencida.licencaVencida)
        // Nova: licenciada há até 7 dias.
        val hoje = java.time.LocalDate.parse("2026-12-15")
        assertEquals(true, Confiabilidade.nova(uhf.copy(licenciadaEm = "2026-12-10"), hoje))
        assertEquals(false, Confiabilidade.nova(uhf.copy(licenciadaEm = "2026-11-01"), hoje))
        assertEquals(1, filtrar(listOf(uhf.copy(licenciadaEm = "2026-12-10"), maceio), Filtro(soNovas = true), null, agora = agora).size)
        // Ida e volta no JSON.
        val ida = BaseRepetidoras.de(BaseRepetidoras.paraJson(uhf.copy(afericoes = votos, licencaValidade = "2027-01-01")))
        assertEquals(4, ida.afericoes.size); assertEquals("2027-01-01", ida.licencaValidade)
    }

    @Test fun direcaoPeloGps() {
        assertEquals(123f, Geo.rumoGps(true, 123f, 10f, 1_000)!!, 0f)
        assertEquals(null, Geo.rumoGps(true, 123f, 0.5f, 1_000)) // parado
        assertEquals(null, Geo.rumoGps(true, 123f, 10f, 60_000)) // leitura velha
        assertEquals(null, Geo.rumoGps(false, 0f, 10f, 1_000))
    }

    @Test fun data() {
        assertEquals("10/12/2026", formatarData("2026-12-10"))
    }

    @Test fun dataIso() {
        assertEquals("14/12/2026", formatarData("2026-12-14T18:00:00Z"))
    }

    @Test fun setaRelativaAoAparelho() {
        assertEquals(90.0, anguloSeta(90.0, null), 1e-9)
        assertEquals(350.0, anguloSeta(10.0, 20.0), 1e-9)
        assertEquals(0.0, anguloSeta(45.0, 45.0), 1e-9)
    }

    @Test fun favoritasPrimeiroEFiltro() {
        val base = listOf(maceio, brasilia, uhf)
        val aqui = Posicao(-15.79, -47.88)
        val fav = setOf(maceio.chave)
        assertEquals(maceio, filtrar(base, Filtro(), aqui, fav).first().repetidora)
        assertEquals(listOf(maceio), filtrar(base, Filtro(soFavoritas = true), aqui, fav).map { it.repetidora })
    }

    @Test fun mesclaSincronizacao() {
        val a = brasilia.copy(num = 1)
        val b = uhf.copy(num = 2)
        val local = listOf(a, b, maceio)
        val novoTom = a.copy(tomHz = 100.0)
        val r = BaseRepetidoras.mesclar(local, listOf(novoTom to false, b to true, maceio.copy(num = 3) to false))
        assertEquals(setOf(1L, 3L), r.map { it.num }.toSet())
        assertEquals(100.0, r.first { it.num == 1L }.tomHz!!, 1e-9)
    }

    @Test fun jsonIdaEVolta() {
        val r = brasilia.copy(num = 7, situacao = "no_ar", tomHz = 88.5, endereco = "Setor de Rádio e TV Norte, Asa Norte")
        val de = BaseRepetidoras.de(BaseRepetidoras.paraJson(r))
        assertEquals(r, de)
        // Formato da API: sem "id", com "num" e "removida"
        val api = org.json.JSONObject(
            "{\"num\":5,\"indicativo\":\"PT2AAA\",\"rx\":146.71,\"tx\":147.31,\"lat\":-15.7,\"lon\":-47.8," +
                "\"cidade\":\"Brasília\",\"uf\":\"DF\",\"removida\":true}"
        )
        val lista = BaseRepetidoras.lerLista(org.json.JSONArray().put(api))
        assertEquals(5L, lista[0].first.num)
        assertEquals(true, lista[0].second)
        assertEquals("PT2AAA", lista[0].first.id)
    }

    @Test fun historicoEValidacao() {
        val o = org.json.JSONObject(
            """{"historico_id":7,"criado_em":"2026-12-15T02:00:00Z","indicativo":"PT2VHF","acao":"sugestao",""" +
                """"campo":"tom","valor_antigo":"67.0","valor_novo":"88.5","comentario":"testado","sim":1,"nao":0}""",
        )
        val e = Historico.de(o)
        assertEquals(7L, e.id)
        assertEquals("pendente", e.estado)
        assertEquals("Sugeriu tom ctcss: 88.5 (era 67.0)", Historico.descrever(e))
        assertEquals("Aferiu: fora do ar", Historico.descrever(e.copy(tipo = "verificacao", resultado = "fora_do_ar")))
        assertEquals("147.330", Historico.validar(CampoCorrecao.ESCUTA, "147,33"))
        assertEquals("88.5", Historico.validar(CampoCorrecao.TOM, "88,5 Hz"))
        assertEquals("D-STAR", Historico.validar(CampoCorrecao.MODO, "dstar"))
        assertEquals(true, runCatching { Historico.validar(CampoCorrecao.ESCUTA, "120") }.isFailure)
        assertEquals(true, runCatching { Historico.validar(CampoCorrecao.TOM, "10") }.isFailure)
        assertEquals("tx", CampoCorrecao.ESCUTA.campo) // escuta = tx da estação
        val labre = e.copy(tipo = "verificacao", resultado = "no_ar", indicativo = "PT2PAG", comentario = "LABRE-DF")
        assertEquals("PT2PAG (LABRE-DF)", Historico.autor(labre))
        assertEquals(null, Historico.comentario(labre))
    }

    @Test fun gridParaCoordenadas() {
        val p = Geo.deLocator("gh64be")!!
        assertEquals("GH64be", Geo.locator(p.lat, p.lon))
        assertEquals(null, Geo.deLocator("ZZ99"))
        val q = Geo.deLocator("GH64")!!
        assertEquals("GH64", Geo.locator(q.lat, q.lon).take(4))
    }

    @Test fun filtroNaoVerificadas() {
        val agora = java.time.Instant.parse("2026-12-15T12:00:00Z")
        val antiga = maceio.copy(situacao = "no_ar", verificadaEm = "2026-01-01")
        val base = listOf(antiga, uhf, brasilia.copy(situacao = "no_ar", verificadaEm = "2026-12-14"))
        assertEquals(2, filtrar(base, Filtro(situacoes = setOf(FiltroSituacao.NAO_VERIFICADAS)), null, agora = agora).size)
    }

    @Test fun incluirRepetidora() {
        val n = NovaRepetidora("py2xyz", "146,850", "146,250", tom = "88,5", cidade = "Teixeira de Freitas", uf = "ba", posicao = "-17,53, -39,74")
        val c = Inclusao.corpo(n)
        assertEquals("PY2XYZ", c.getString("indicativo"))
        assertEquals(146.85, c.getDouble("tx"), 1e-9) // escuta = tx da estação
        assertEquals(146.25, c.getDouble("rx"), 1e-9)
        assertEquals(88.5, c.getDouble("tom"), 1e-9)
        assertEquals("BA", c.getString("uf"))
        assertEquals(-17.53, c.getDouble("lat"), 1e-9)
        val g = Inclusao.corpo(n.copy(posicao = "GH64be"))
        assertEquals("GH64be", Geo.locator(g.getDouble("lat"), g.getDouble("lon")))
        assertEquals("146.250", Inclusao.comShift("146,85", -0.6))
        assertEquals(true, runCatching { Inclusao.corpo(n.copy(posicao = "")) }.isFailure)
        assertEquals(true, runCatching { Inclusao.corpo(n.copy(escuta = "100")) }.isFailure)
        assertEquals(true, runCatching { Inclusao.corpo(n.copy(uf = "XX")) }.isFailure)
        assertEquals(Posicao(-15.79, -47.88), Inclusao.lerPosicao("-15.79 -47.88"))
    }

    /** Matriz aparelho→mundo para o aparelho virado para [rumo] graus, com a tela inclinada [inclinacao] graus
     *  a partir da horizontal (0 = deitado, 90 = em pé, 100 = em pé com o topo para trás). */
    private fun matriz(rumo: Double, inclinacao: Double): FloatArray {
        val t = Math.toRadians(inclinacao)
        val h = Math.toRadians(rumo)
        // Primeiro inclina em torno de X (aparelho virado para o norte), depois gira em torno do eixo vertical.
        val a = arrayOf(doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, Math.cos(t), -Math.sin(t)), doubleArrayOf(0.0, Math.sin(t), Math.cos(t)))
        val g = arrayOf(doubleArrayOf(Math.cos(h), Math.sin(h), 0.0), doubleArrayOf(-Math.sin(h), Math.cos(h), 0.0), doubleArrayOf(0.0, 0.0, 1.0))
        return FloatArray(9) { k -> val i = k / 3; val j = k % 3; (0..2).sumOf { g[i][it] * a[it][j] }.toFloat() }
    }

    @Test fun rumoDaTelaSemInverter() {
        for (rumo in listOf(0.0, 45.0, 90.0, 200.0, 315.0)) {
            for (incl in listOf(0.0, 30.0, 60.0, 89.0, 90.0, 100.0, 120.0)) {
                val m = matriz(rumo, incl)
                val r = Geo.rumoTela(m, 0)!!
                val dif = Math.abs(((r - rumo + 540) % 360) - 180)
                assertTrue("rumo $rumo, inclinação $incl: deu $r", dif < 0.5)
            }
        }
        // O jeito antigo (getOrientation: atan2(m[1], m[4])) virava 180° com o topo inclinado para trás.
        val m = matriz(0.0, 100.0)
        val antigo = (Math.toDegrees(Math.atan2(m[1].toDouble(), m[4].toDouble())) + 360) % 360
        assertEquals(180.0, antigo, 0.5)
        // Tela girada 90° (paisagem): o topo da tela é o +X do aparelho.
        assertEquals(90.0, Geo.rumoTela(matriz(0.0, 0.0), 90)!!, 0.5)
    }

    @Test fun estrelas() {
        val agora = java.time.Instant.parse("2026-12-17T12:00:00Z")
        fun e(r: Repetidora) = Estrelas.de(r, agora)
        val sim = { ind: String -> Afericao(ind, true, "2026-12-15T10:00:00Z") }
        assertEquals(2, e(uhf)) // nunca aferida
        assertEquals(4, e(uhf.copy(afericoes = listOf(sim("PT2AAA")))))
        assertEquals(5, e(uhf.copy(afericoes = listOf(sim("PT2AAA"), sim("PT2BBB")))))
        assertEquals(3, e(uhf.copy(afericoes = listOf(Afericao("PT2AAA", true, "2026-10-01T10:00:00Z"))))) // sem recente
        assertEquals(1, e(uhf.copy(afericoes = listOf(Afericao("PT2AAA", false, "2026-12-15T10:00:00Z")))))
        // Licença: vencida há até 30 dias perde 1; até 1 ano perde 2; mais de 1 ano fica com 1.
        val cinco = uhf.copy(afericoes = listOf(sim("PT2AAA"), sim("PT2BBB")))
        assertEquals(5, e(cinco.copy(licencaValidade = "2027-05-01")))
        assertEquals(4, e(cinco.copy(licencaValidade = "2026-12-01")))
        assertEquals(3, e(cinco.copy(licencaValidade = "2026-06-01")))
        assertEquals(1, e(cinco.copy(licencaValidade = "2025-06-01")))
    }

    @Test fun shiftPadrao() {
        assertEquals(-0.6, ShiftPadrao.de(146.73)!!, 1e-9)
        assertEquals(0.6, ShiftPadrao.de(147.36)!!, 1e-9)
        assertEquals(-5.0, ShiftPadrao.de(439.15)!!, 1e-9)
        assertEquals(-0.1, ShiftPadrao.de(29.62)!!, 1e-9)
        assertEquals(null, ShiftPadrao.aviso(146.73, 146.13))
        assertTrue(ShiftPadrao.aviso(146.73, 147.33)!!.contains("−600 kHz"))
        assertEquals(null, ShiftPadrao.aviso(915.5, 902.5)) // sem padrão
    }

    @Test fun dstarRptEContato() {
        assertEquals("PT2AAA B", Dstar.rpt1("PT2AAA"))
        assertEquals("PT2AAA G", Dstar.rpt2("pt2aaa"))
        assertEquals("PY2KIC C", Dstar.rpt1("PY2KIC", "C"))
        assertEquals("PP5AB  B", Dstar.rpt1("PP5AB"))
        assertEquals("PT2AAA B", Dstar.normalizar("pt2aaa b"))
        assertEquals("PT2AAA B", Dstar.normalizar("PT2AAA  B"))
        assertEquals(null, Dstar.normalizar("PT2AAAAAB"))
        assertEquals("a@b.com", Contato.validar(" a@b.com "))
        assertEquals("(61) 99999-0000", Contato.validar("(61) 99999-0000"))
        assertTrue(runCatching { Contato.validar("xyz") }.isFailure)
        val corpo = Inclusao.corpo(
            NovaRepetidora("PT2DST", "439.4", "434.4", modo = "D-STAR", cidade = "Brasília", uf = "DF", posicao = "GH64be",
                tipo = "hotspot", contato = "pt2dst@exemplo.com"),
        )
        assertEquals("PT2DST B", corpo.getString("rpt1"))
        assertEquals("PT2DST G", corpo.getString("rpt2"))
        assertEquals("hotspot", corpo.getString("tipo"))
        assertEquals("pt2dst@exemplo.com", corpo.getString("contato"))
        val r = BaseRepetidoras.de(org.json.JSONObject(
            "{\"num\":9,\"indicativo\":\"PT2DST\",\"rx\":434.4,\"tx\":439.4,\"lat\":-15.7,\"lon\":-47.8,\"cidade\":\"Brasília\",\"uf\":\"DF\"," +
                "\"tipo\":\"hotspot\",\"rpt1\":\"PT2DST C\",\"contato\":\"61999990000\"}"))
        assertTrue(r.hotspot); assertEquals("PT2DST C", r.rpt1); assertEquals("61999990000", r.contato)
        assertEquals(null, r.moduloDstar) // sem modo D-STAR
        assertEquals("C", r.copy(modo = "D-STAR").moduloDstar)
        assertEquals("B", r.copy(modo = "D-STAR", rpt1 = null).moduloDstar)
        assertEquals(r, BaseRepetidoras.de(BaseRepetidoras.paraJson(r)))
        assertEquals(1, filtrar(listOf(r, maceio), Filtro(tipo = FiltroTipo.HOTSPOTS), null, emptySet()).size)
        assertEquals(1, filtrar(listOf(r, maceio), Filtro(tipo = FiltroTipo.REPETIDORAS), null, emptySet()).size)
    }

    @Test fun regraDeFrequencias() {
        assertEquals(null, FaixasAnatel.erro(146.85, 146.25, "repetidora", "FM"))
        assertEquals(null, FaixasAnatel.erro(147.33, 147.93, null, null))
        assertEquals(null, FaixasAnatel.erro(439.4, 434.4, null, "D-STAR"))
        assertEquals(null, FaixasAnatel.erro(51.8, 51.3, null, null))
        assertTrue(FaixasAnatel.erro(438.5, 433.5, null, null)!!.contains("fora das subfaixas"))
        assertTrue(FaixasAnatel.erro(146.85, 147.45, null, null)!!.contains("146.000 e 146.390"))
        // Simplex: só hotspot digital ou APRS.
        assertTrue(FaixasAnatel.erro(145.57, 145.57, "repetidora", "FM")!!.startsWith("Simplex"))
        assertTrue(FaixasAnatel.erro(145.57, 145.57, "hotspot", "FM") != null)
        assertEquals(null, FaixasAnatel.erro(434.95, 434.95, "hotspot", "DMR"))
        assertEquals(null, FaixasAnatel.erro(145.57, 145.57, "repetidora", "APRS"))
        assertEquals(-0.5, ShiftPadrao.de(51.8)!!, 1e-9)
        assertEquals(-25.0, ShiftPadrao.de(927.5)!!, 1e-9)
        assertEquals(listOf("APRS"), uhf.copy(modo = "aprs").modos)
        val n = NovaRepetidora("PY2XYZ", "438,5", "433,5", cidade = "X", uf = "SP", posicao = "GG66")
        assertTrue(runCatching { Inclusao.corpo(n) }.isFailure)
        // Correção: repetidora já fora da regra não bloqueia; dentro, bloqueia o que a tiraria da regra.
        val ok = brasilia.copy(rxEstacao = 146.25, txEstacao = 146.85)
        assertTrue(Historico.erroFrequencia(ok, CampoCorrecao.TRANSMITE, "147,45") != null)
        assertEquals(null, Historico.erroFrequencia(ok, CampoCorrecao.TRANSMITE, "146,26"))
        assertEquals(null, Historico.erroFrequencia(ok.copy(rxEstacao = 140.0), CampoCorrecao.TRANSMITE, "147,45"))
        assertEquals(51, TONS_CTCSS.size)
    }

    @Test fun shiftDaBandaEResponsavel() {
        assertEquals(listOf(-0.6, 0.6), FaixasAnatel.opcoesShift(147.18, false))
        assertEquals(listOf(-0.6, 0.6, 0.0), FaixasAnatel.opcoesShift(null, true))
        assertEquals(listOf(-5.0), FaixasAnatel.opcoesShift(439.5, false))
        assertEquals("147.180", formatarMhz(147.18))
        val n = NovaRepetidora("PP7TT", "147,18", "147,78", cidade = "Junqueiro", uf = "AL", posicao = "-9.9, -36.47", responsavel = "pp7abc")
        assertEquals("PP7ABC", Inclusao.corpo(n).getString("responsavel"))
        assertEquals("José da Silva", Inclusao.corpo(n.copy(responsavel = " José  da Silva ")).getString("responsavel"))
        assertTrue(runCatching { Inclusao.corpo(n.copy(responsavel = "x")) }.isFailure)
        assertEquals("PY2XYZ", Historico.validar(CampoCorrecao.RESPONSAVEL, "py2xyz"))
        assertEquals("PY2XYZ", Responsavel.indicativo("py2xyz"))
        assertEquals(null, Responsavel.indicativo("José da Silva"))
        val r = brasilia.copy(responsavel = "Associação Exemplo", fistel = "50012345678")
        assertEquals(r, BaseRepetidoras.de(BaseRepetidoras.paraJson(r)))
    }

    @Test fun filtroSalvoEMarcavel() {
        assertEquals(false, Filtro().ativo)
        val f = Filtro(bandas = setOf(Banda.M2, Banda.CM70), modos = setOf("FM", "D-STAR"), situacoes = setOf(FiltroSituacao.NO_AR),
            uf = "DF", raioKm = 50, tipo = FiltroTipo.HOTSPOTS, texto = "busca")
        val lido = FiltroSalvo.de(FiltroSalvo.paraJson(f).toString())
        assertEquals(f.copy(texto = ""), lido)
        assertEquals(Filtro(), FiltroSalvo.de(null))
        assertEquals(Filtro(), FiltroSalvo.de("lixo"))
        assertEquals(emptySet<String>(), FiltroSalvo.de(FiltroSalvo.paraJson(Filtro(modos = emptySet())).toString()).modos)
        // Vários modos: FM ou DMR.
        val dmr = uhf.copy(modo = "DMR")
        assertEquals(2, filtrar(listOf(maceio, dmr, uhf.copy(modo = "D-STAR")), Filtro(modos = setOf("FM", "DMR")), null).size)
    }

    @Test fun avisoDeFontesAtualizadas() {
        val itens = org.json.JSONArray(
            """[
            {"quando":"2026-12-25T18:50:46Z","tipo":"ajuste","n":7,"repetidoras":7,"fonte":"triagem do Alex (PT2VHF): indicativo novo na Anatel"},
            {"quando":"2026-12-26T01:48:45Z","tipo":"inclusao","n":30,"repetidoras":30,"fonte":"importação da Anatel (sincronização)"},
            {"quando":"2026-12-22T18:37:24Z","tipo":"inclusao","n":226,"repetidoras":226,"fonte":"importação do KML do PT2VHF APRS Client (22/12/2026)"},
            {"quando":"2026-12-17T13:18:05Z","tipo":"ajuste","n":84,"repetidoras":42,"fonte":"importação do dstar.com.br (módulo D-STAR)"},
            {"quando":"2026-12-15T00:00:00Z","tipo":"afericao","n":1,"repetidoras":1,"fonte":"LABRE-DF"},
            {"quando":"2026-12-14T22:17:42Z","tipo":"inclusao","n":1301,"repetidoras":1301,"fonte":"carga inicial"}
            ]""",
        )
        val hoje = java.time.LocalDate.of(2026, 12, 27)
        val cargas = Fontes.ler(itens, java.time.ZoneId.of("America/Sao_Paulo"))
        assertEquals(listOf("Anatel", "PT2VHF APRS Client", "dstar.com.br", "LABRE-DF"), cargas.map { it.fonte })
        // Primeira vez: só os últimos 7 dias; a data é a do fuso local.
        assertEquals(
            listOf("Anatel (25/12/2026): 30 repetidoras novas", "PT2VHF APRS Client (22/12/2026): 226 repetidoras novas"),
            Fontes.linhas(Fontes.aAvisar(cargas, null, hoje)),
        )
        assertEquals("dstar.com.br (17/12/2026): 42 repetidoras corrigidas", Fontes.linhas(cargas)[2])
        assertEquals("LABRE-DF (15/12/2026): 1 repetidora aferida", Fontes.linhas(cargas)[3])
        // Depois do OK não repete; uma carga nova, sim.
        val vistas = cargas.map { it.chave }.toSet()
        assertEquals(emptyList<CargaFonte>(), Fontes.aAvisar(cargas, vistas, hoje))
        assertEquals(listOf(cargas[0]), Fontes.aAvisar(cargas, vistas - cargas[0].chave, hoje))
    }

    @Test fun boasVindasAosNovatosUmaVezPorRodada() {
        val n = Novatos.ler(org.json.JSONObject("""{"mes":"2026-12","rodada":"2026-12-25","total":2,"indicativos":["PU2AAA","PU5BBB"]}"""))!!
        assertEquals(listOf("PU2AAA", "PU5BBB"), n.indicativos)
        assertEquals("dezembro de 2026", n.nomeMes)
        assertEquals(n, Novatos.aMostrar(n, null))
        assertEquals(null, Novatos.aMostrar(n, "2026-12-25")) // já deu OK
        assertEquals(n, Novatos.aMostrar(n, "2026-12-21")) // rodada nova
        // Mês sem novatos: nada a mostrar.
        assertEquals(null, Novatos.ler(org.json.JSONObject("""{"mes":"2027-01","rodada":null,"total":0,"indicativos":[]}""")))
    }
}

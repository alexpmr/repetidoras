package com.pt2vhf.repetidoras.core

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

/**
 * Uma repetidora da base. As frequências vêm do ponto de vista da estação:
 * o radioamador escuta em [txEstacao] e transmite em [rxEstacao].
 */
data class Repetidora(
    val id: String,
    val indicativo: String,
    val rxEstacao: Double,
    val txEstacao: Double,
    val satelite: Boolean,
    val potenciaW: Double?,
    val alturaM: Double?,
    val altitudeM: Double?,
    val lat: Double,
    val lon: Double,
    val cidade: String,
    val uf: String,
    /** Tom CTCSS de acesso, em Hz, quando conhecido. */
    val tomHz: Double? = null,
    /** Modo (FM, DMR…), quando conhecido. */
    val modo: String? = null,
    /** De onde veio o complemento (tom, modo ou a própria repetidora), quando há. */
    val fonte: String? = null,
    /** Data (AAAA-MM-DD) da última verificação no ar, quando conhecida. */
    val verificadaEm: String? = null,
    val verificadaPor: String? = null,
    val obs: String? = null,
    /** Id numérico da repetidora no banco do site; null na base empacotada antes da primeira sincronização. */
    val num: Long? = null,
    /** Situação na base colaborativa: desconhecida, no_ar, fora_do_ar ou desativada. */
    val situacao: String? = null,
    /** Validade da licença na Anatel (AAAA-MM-DD), quando casou com a base da Anatel. */
    val licencaValidade: String? = null,
    /** Data da licença na Anatel (AAAA-MM-DD): repetidora nova quando recente. */
    val licenciadaEm: String? = null,
    /** Aferições recentes, a última de cada indicativo (para o selo de confiança). */
    val afericoes: List<Afericao> = emptyList(),
    /** Indicativo de quem incluiu a repetidora pelo app (não afere a própria, item 25); null nas das fontes. */
    val incluidaPor: String? = null,
    /** Endereço aproximado pelas coordenadas (OpenStreetMap, gerado pelo site), item 26; não substitui cidade/UF. */
    val endereco: String? = null,
    /** D-STAR (item 35): RPT1 (módulo no 8º caractere, ex.: "PT2AAA B") e RPT2 (gateway, "PT2AAA G"). */
    val rpt1: String? = null,
    val rpt2: String? = null,
    /** Item 36: contato do responsável (e-mail ou telefone) e observação livre dele. */
    val contato: String? = null,
    val contatoObs: String? = null,
    /** Itens 47 e 55: responsável (nome do titular na Anatel, ou indicativo), opcional. */
    val responsavel: String? = null,
    /** Item 55: número Fistel da estação na Anatel (só leitura). */
    val fistel: String? = null,
    /** Item 37: "repetidora" (padrão) ou "hotspot". */
    val tipo: String? = null,
) {
    val hotspot: Boolean get() = tipo == "hotspot"

    /** Item 38: módulo D-STAR (8º caractere do RPT1), "B" quando a base não informa. */
    val moduloDstar: String? get() = if ("D-STAR" !in modos) null else rpt1?.takeIf { it.length == 8 }?.last()?.toString() ?: "B"

    /**
     * Chave única e estável entre a base empacotada e a do site (favoritas usam esta chave):
     * o mesmo indicativo pode ter mais de uma frequência ou cidade.
     */
    val chave: String get() = "$indicativo|$txEstacao|$rxEstacao|$uf|$cidade"

    /** Frequência que o radioamador escuta (saída da repetidora). */
    val escuta: Double get() = txEstacao

    /** Frequência que o radioamador transmite (entrada da repetidora). */
    val transmite: Double get() = rxEstacao

    /** Deslocamento para programar o rádio: transmite − escuta, em MHz. */
    val shift: Double get() = transmite - escuta

    val banda: Banda get() = Banda.de(escuta)

    /** Modos separados: "FM + D-STAR" -> [FM, D-STAR]. Vazio quando não informado. */
    val modos: List<String> get() = modo?.split('+')?.map { normalizarModo(it) }?.filter { it.isNotEmpty() }?.distinct() ?: emptyList()

    /** Modos para o filtro: sem modo informado, vale FM (a grande maioria das repetidoras analógicas). */
    val modosFiltro: List<String> get() = modos.ifEmpty { listOf("FM") }

    /** Situação pela última aferição: no ar, fora do ar (inclui desativada) ou não aferida. */
    val estado: Estado
        get() = when (situacao) {
            "no_ar" -> Estado.NO_AR
            "fora_do_ar", "desativada" -> Estado.FORA_DO_AR
            else -> if (verificadaEm != null) Estado.NO_AR else Estado.NAO_AFERIDA
        }
}

enum class Estado { NO_AR, FORA_DO_AR, NAO_AFERIDA }

/** Modos oferecidos no filtro, sempre nesta ordem (um por vez). */
val MODOS = listOf("FM", "D-STAR", "DMR", "C4FM", "APRS")

/** Modos digitais: hotspot simplex só nesses (item 40). APRS (digipeater) é sempre simplex. */
val MODOS_DIGITAIS = listOf("D-STAR", "DMR", "C4FM", "APRS")

fun normalizarModo(m: String): String = when (val t = m.trim().uppercase()) {
    "DSTAR", "D STAR", "D-STAR" -> "D-STAR"
    "YSF", "FUSION", "SYSTEM FUSION", "C4FM" -> "C4FM"
    "DMR" -> "DMR"
    "APRS", "DIGIPEATER", "DIGI" -> "APRS"
    "FM", "ANALOGICO", "ANALÓGICO" -> "FM"
    else -> t
}

enum class Banda(val nome: String, val minMhz: Double, val maxMhz: Double) {
    M10("10 m", 28.0, 29.7),
    M6("6 m", 50.0, 54.0),
    M2("2 m", 144.0, 148.0),
    M125("1,25 m", 219.0, 225.0),
    CM70("70 cm", 420.0, 450.0),
    CM33("33 cm", 902.0, 928.0),
    CM23("23 cm", 1240.0, 1300.0),
    OUTRA("Outra", 0.0, 0.0);

    companion object {
        fun de(mhz: Double): Banda =
            entries.firstOrNull { it != OUTRA && mhz >= it.minMhz && mhz <= it.maxMhz } ?: OUTRA
    }
}

/**
 * Item 40: subfaixas de repetidoras do Ato Anatel 926/2024 (Tabelas XIII a XIX), na visão do radioamador:
 * a saída da repetidora é onde ele escuta, a entrada é onde ele transmite.
 */
object FaixasAnatel {
    data class Par(val banda: String, val saida: ClosedFloatingPointRange<Double>, val entrada: ClosedFloatingPointRange<Double>) {
        /** Shift (transmite − escuta) do par, em MHz. */
        val shift: Double get() = Math.round((entrada.start - saida.start) * 1000) / 1000.0
    }

    private const val E = 0.0005

    val PARES = listOf(
        Par("10 m", 29.620..29.700, 29.520..29.590),
        Par("6 m", 51.610..52.000, 51.110..51.500),
        Par("2 m", 145.200..145.500, 144.600..144.900),
        Par("2 m", 146.600..146.990, 146.000..146.390),
        Par("2 m", 146.990..147.400, 147.590..148.000),
        Par("1,25 m", 223.850..225.000, 222.250..223.400),
        Par("70 cm", 439.000..440.000, 434.000..435.000),
        Par("33 cm", 927.125..928.000, 902.125..903.000),
        Par("23 cm", 1282.000..1288.000, 1270.000..1276.000),
    )

    /**
     * Item 46: shifts que a banda da escuta permite pelas subfaixas (2 m: −600 kHz e +600 kHz; 70 cm: −5 MHz…),
     * mais simplex quando permitido. Sem escuta válida, os de 2 m.
     */
    fun opcoesShift(escuta: Double?, simplex: Boolean): List<Double> {
        val banda = escuta?.let { Banda.de(it).nome } ?: "2 m"
        val s = PARES.filter { it.banda == banda }.map { it.shift }.distinct().sorted()
        return if (simplex) s + 0.0 else s
    }

    private fun dentro(f: Double, r: ClosedFloatingPointRange<Double>) = f >= r.start - E && f <= r.endInclusive + E

    /** Pares cuja saída contém a escuta (146,990 está em dois). */
    fun paresDaEscuta(escuta: Double): List<Par> = PARES.filter { dentro(escuta, it.saida) }

    fun simplexPermitido(tipo: String?, modo: String?): Boolean {
        val m = modo?.split('+')?.map { normalizarModo(it) } ?: emptyList()
        return "APRS" in m || (tipo == "hotspot" && m.any { it in MODOS_DIGITAIS })
    }

    /**
     * Confere escuta e transmissão contra a regra. Null quando está certo; senão a mensagem para o usuário.
     * Simplex só para hotspot de modo digital (D-STAR, DMR, C4FM, APRS) ou para APRS.
     */
    fun erro(escuta: Double, transmite: Double, tipo: String?, modo: String?): String? {
        if (Banda.de(escuta) == Banda.OUTRA) return "A frequência de escuta não está numa banda de radioamador."
        if (kotlin.math.abs(transmite - escuta) < E) {
            if (simplexPermitido(tipo, modo)) return null
            return "Simplex só para hotspot de modo digital (D-STAR, DMR, C4FM ou APRS) ou para digipeater APRS. " +
                "Repetidora precisa de shift + ou −."
        }
        val pares = paresDaEscuta(escuta)
        if (pares.isEmpty()) return "Escuta fora das subfaixas de saída de repetidoras da Anatel. ${saidas(Banda.de(escuta))}"
        if (pares.any { dentro(transmite, it.entrada) }) return null
        val p = pares.first()
        return "Com escuta em ${formatarMhz(escuta)}, a transmissão deve ficar entre ${formatarMhz(p.entrada.start)} e " +
            "${formatarMhz(p.entrada.endInclusive)} MHz (shift ${formatarShift(p.shift)})."
    }

    /** "Saídas em 2 m: 145,200 a 145,500; ..." para orientar quem digitou fora. */
    fun saidas(b: Banda): String {
        val ps = PARES.filter { it.banda == b.nome }
        if (ps.isEmpty()) return ""
        return "Saídas em ${b.nome}: " + ps.joinToString("; ") { "${formatarMhz(it.saida.start)} a ${formatarMhz(it.saida.endInclusive)}" } + " MHz."
    }
}

/**
 * Itens 33 e 40: shift padrão (MHz, transmissão − escuta) pela frequência de escuta, pelas subfaixas da Anatel.
 * Null fora delas.
 */
object ShiftPadrao {
    fun de(escuta: Double): Double? = FaixasAnatel.paresDaEscuta(escuta).firstOrNull()?.shift

    /** Aviso quando o shift difere do padrão; null se confere ou não há padrão. */
    fun aviso(escuta: Double, transmite: Double): String? {
        val p = de(escuta) ?: return null
        if (kotlin.math.abs((transmite - escuta) - p) < 0.0015) return null
        return "Atenção: o shift comum nessa frequência é ${formatarShift(p)}. Confira se a transmissão está certa."
    }
}

/** Item 55: responsável é o nome do titular (como na Anatel) ou um indicativo; até 200 caracteres. */
object Responsavel {
    fun validar(s: String): String {
        val t = s.trim().replace(Regex("\\s+"), " ")
        require(t.length in 2..200) { "Responsável: nome ou indicativo, até 200 caracteres." }
        return if (' ' !in t) Indicativo.normalizar(t) ?: t else t
    }

    /** O indicativo, quando o responsável é um indicativo (para abrir a consulta). */
    fun indicativo(s: String?): String? = s?.takeIf { ' ' !in it.trim() }?.let { Indicativo.normalizar(it) }
}

/** Item 35: RPT1/RPT2 do D-STAR, sempre com 8 caracteres e o módulo (ou G) no 8º. */
object Dstar {
    val MODULOS = listOf("A", "B", "C")

    /** "PT2AAA" + "B" → "PT2AAA B"; indicativo com 7 letras fica colado ("PP5ABCD" não cabe: null). */
    fun rpt(indicativo: String, modulo: String): String? {
        val ind = indicativo.trim().uppercase().substringBefore('-')
        if (ind.isEmpty() || ind.length > 7 || modulo.length != 1) return null
        return ind.padEnd(7, ' ') + modulo.uppercase()
    }

    fun rpt1(indicativo: String, modulo: String = "B") = rpt(indicativo, modulo)
    fun rpt2(indicativo: String) = rpt(indicativo, "G")

    /** Confere um RPT digitado: até 8 caracteres, 8º é letra; devolve com 8 caracteres. */
    fun normalizar(s: String): String? {
        val t = s.uppercase().trim()
        if (t.length < 2) return null
        val modulo = t.last()
        if (!modulo.isLetter()) return null
        val base = t.dropLast(1).trim()
        if (base.isEmpty() || base.length > 7 || !base.all { it.isLetterOrDigit() }) return null
        return base.padEnd(7, ' ') + modulo
    }
}

/** Item 36: contato do responsável, e-mail ou telefone. */
object Contato {
    private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun eEmail(s: String) = EMAIL.matches(s.trim())
    fun telefone(s: String): String? = s.filter { it.isDigit() || it == '+' }.takeIf { it.count(Char::isDigit) in 8..15 }

    fun validar(s: String): String {
        val t = s.trim()
        require(t.length <= 120 && (eEmail(t) || telefone(t) != null)) { "Contato: um e-mail ou um telefone com DDD." }
        return t
    }
}

fun formatarMhz(mhz: Double): String = String.format(java.util.Locale.ROOT, "%.4f", mhz).let {
    // 147.3600 -> 147.360; 434.0250 -> 434.025; mantém ao menos 3 casas
    if (it.endsWith("0")) it.dropLast(1) else it
}

fun formatarShift(mhz: Double): String {
    if (abs(mhz) < 0.0005) return "simplex"
    val sinal = if (mhz > 0) "+" else "−"
    val v = abs(mhz)
    return if (v < 1.0) "$sinal${Math.round(v * 1000)} kHz"
    else sinal + String.format(java.util.Locale.ROOT, "%.3f", v).trimEnd('0').trimEnd('.') + " MHz"
}

fun formatarTom(hz: Double): String = String.format(java.util.Locale("pt", "BR"), "%.1f Hz", hz)

/** "2026-12-10" ou "2026-12-10T18:00:00Z" -> "10/12/2026"; outro formato volta como veio. */
fun formatarData(iso: String): String {
    val p = iso.take(10).split('-')
    return if (p.size == 3 && p.all { it.isNotEmpty() && it.all(Char::isDigit) }) "${p[2]}/${p[1]}/${p[0]}" else iso
}

object BaseRepetidoras {
    private fun texto(o: JSONObject, nome: String): String? =
        if (!o.has(nome) || o.isNull(nome)) null else o.optString(nome).trim().ifBlank { null }

    /** Lê o repetidoras.json do app ou a resposta de lista.php do site (mesmo formato, com "num"). */
    fun ler(json: String): List<Repetidora> = lerLista(JSONObject(json).getJSONArray("repetidoras"))
        .filter { !it.second }.map { it.first }

    /** Cada repetidora com o indicador "removida" (só vem do site). */
    fun lerLista(lista: JSONArray): List<Pair<Repetidora, Boolean>> =
        (0 until lista.length()).map { i -> lista.getJSONObject(i).let { de(it) to it.optBoolean("removida", false) } }

    fun de(o: JSONObject): Repetidora {
        fun num(n: String): Double? = if (!o.has(n) || o.isNull(n)) null else o.getDouble(n)
        val indicativo = o.getString("indicativo")
        return Repetidora(
            id = texto(o, "id") ?: indicativo,
            indicativo = indicativo,
            rxEstacao = o.getDouble("rx"),
            txEstacao = o.getDouble("tx"),
            satelite = o.optBoolean("satelite", false),
            potenciaW = num("potencia"),
            alturaM = num("altura"),
            altitudeM = num("altitude"),
            lat = o.getDouble("lat"),
            lon = o.getDouble("lon"),
            cidade = o.optString("cidade"),
            uf = o.optString("uf"),
            tomHz = num("tom"),
            modo = texto(o, "modo"),
            fonte = texto(o, "fonte"),
            verificadaEm = texto(o, "verificada_em"),
            verificadaPor = texto(o, "verificada_por"),
            obs = texto(o, "obs"),
            num = if (!o.has("num") || o.isNull("num")) null else o.getLong("num"),
            situacao = texto(o, "situacao"),
            licencaValidade = texto(o, "licenca_validade"),
            licenciadaEm = texto(o, "licenciada_em"),
            incluidaPor = texto(o, "incluida_por"),
            endereco = texto(o, "endereco"),
            rpt1 = texto(o, "rpt1"),
            rpt2 = texto(o, "rpt2"),
            contato = texto(o, "contato"),
            contatoObs = texto(o, "contato_obs"),
            responsavel = texto(o, "responsavel"),
            fistel = texto(o, "fistel"),
            tipo = texto(o, "tipo"),
            afericoes = o.optJSONArray("afericoes")?.let { a ->
                (0 until a.length()).mapNotNull { i ->
                    val x = a.optJSONObject(i) ?: return@mapNotNull null
                    val em = texto(x, "em") ?: return@mapNotNull null
                    Afericao(texto(x, "indicativo") ?: "?", x.optString("resultado") == "no_ar", em)
                }
            } ?: emptyList(),
        )
    }

    /** Volta ao formato JSON da base (para o cache local). */
    fun paraJson(r: Repetidora): JSONObject = JSONObject().apply {
        put("id", r.id); put("indicativo", r.indicativo); put("rx", r.rxEstacao); put("tx", r.txEstacao)
        put("satelite", r.satelite); put("potencia", r.potenciaW ?: JSONObject.NULL)
        put("altura", r.alturaM ?: JSONObject.NULL); put("altitude", r.altitudeM ?: JSONObject.NULL)
        put("lat", r.lat); put("lon", r.lon); put("cidade", r.cidade); put("uf", r.uf)
        put("tom", r.tomHz ?: JSONObject.NULL); put("modo", r.modo ?: JSONObject.NULL)
        put("fonte", r.fonte ?: JSONObject.NULL); put("verificada_em", r.verificadaEm ?: JSONObject.NULL)
        put("verificada_por", r.verificadaPor ?: JSONObject.NULL); put("obs", r.obs ?: JSONObject.NULL)
        put("num", r.num ?: JSONObject.NULL); put("situacao", r.situacao ?: JSONObject.NULL)
        put("licenca_validade", r.licencaValidade ?: JSONObject.NULL); put("licenciada_em", r.licenciadaEm ?: JSONObject.NULL)
        put("incluida_por", r.incluidaPor ?: JSONObject.NULL)
        put("endereco", r.endereco ?: JSONObject.NULL)
        put("rpt1", r.rpt1 ?: JSONObject.NULL); put("rpt2", r.rpt2 ?: JSONObject.NULL)
        put("contato", r.contato ?: JSONObject.NULL); put("contato_obs", r.contatoObs ?: JSONObject.NULL)
        put("tipo", r.tipo ?: JSONObject.NULL)
        put("responsavel", r.responsavel ?: JSONObject.NULL); put("fistel", r.fistel ?: JSONObject.NULL)
        put("afericoes", JSONArray().apply {
            r.afericoes.forEach { put(JSONObject().put("indicativo", it.indicativo).put("resultado", if (it.noAr) "no_ar" else "fora_do_ar").put("em", it.em)) }
        })
    }

    /**
     * Junta à base local o que veio do site: substitui pelo num (ou pela chave, na primeira vez, quando a base
     * empacotada ainda não tem num) e apaga as removidas.
     */
    fun mesclar(local: List<Repetidora>, doSite: List<Pair<Repetidora, Boolean>>): List<Repetidora> {
        val porNum = local.filter { it.num != null }.associateBy { it.num }.toMutableMap()
        val semNum = local.filter { it.num == null }.associateBy { it.chave }.toMutableMap()
        for ((r, removida) in doSite) {
            porNum.remove(r.num)
            semNum.remove(r.chave)
            if (!removida) porNum[r.num] = r
        }
        return porNum.values.toList() + semNum.values
    }
}

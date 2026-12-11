package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Chamado
import com.br.hobi.portal.domain.entity.ChamadoPausa
import com.br.hobi.portal.domain.enums.StatusChamado
import com.br.hobi.portal.dto.chamado.ChamadoResumoResponse
import com.br.hobi.portal.dto.indicadores.AvaliacaoTecnicoResponse
import com.br.hobi.portal.dto.indicadores.PainelIndicadoresResponse
import com.br.hobi.portal.dto.indicadores.SlaResumoResponse
import com.br.hobi.portal.dto.indicadores.TempoMedioTecnicoResponse
import com.br.hobi.portal.dto.indicadores.TotalPorCategoriaResponse
import com.br.hobi.portal.dto.indicadores.TotalPorStatusResponse
import com.br.hobi.portal.dto.indicadores.TotaisPeriodoResponse
import com.br.hobi.portal.repository.ChamadoFiltro
import com.br.hobi.portal.repository.ChamadoPausaRepository
import com.br.hobi.portal.repository.ChamadoRepository
import com.br.hobi.portal.repository.ChamadoSpecification
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.nio.charset.StandardCharsets
import java.time.Clock
import java.time.Duration
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Service
class IndicadoresService(
    private val chamadoRepository: ChamadoRepository,
    private val chamadoPausaRepository: ChamadoPausaRepository,
    private val chamadoSlaService: ChamadoSlaService,
    private val clock: Clock
) {

    @Transactional(readOnly = true)
    fun obterPainel(inicio: OffsetDateTime?, fim: OffsetDateTime?): PainelIndicadoresResponse {
        val agora = OffsetDateTime.now(clock).withOffsetSameInstant(ZoneOffset.UTC)
        val chamados = buscarChamadosNoPeriodo(inicio, fim, agora)
        val pausasPorChamado = carregarPausasAgrupadas(chamados)

        return PainelIndicadoresResponse(
            totais = calcularTotais(chamados),
            sla = calcularSla(chamados, agora),
            temposPorTecnico = calcularTemposPorTecnico(chamados, pausasPorChamado),
            avaliacoesPorTecnico = calcularAvaliacoesPorTecnico(chamados)
        )
    }

    @Transactional(readOnly = true)
    fun obterTotais(inicio: OffsetDateTime?, fim: OffsetDateTime?): TotaisPeriodoResponse {
        val agora = OffsetDateTime.now(clock).withOffsetSameInstant(ZoneOffset.UTC)
        return calcularTotais(buscarChamadosNoPeriodo(inicio, fim, agora))
    }

    @Transactional(readOnly = true)
    fun obterSla(inicio: OffsetDateTime?, fim: OffsetDateTime?): SlaResumoResponse {
        val agora = OffsetDateTime.now(clock).withOffsetSameInstant(ZoneOffset.UTC)
        return calcularSla(buscarChamadosNoPeriodo(inicio, fim, agora), agora)
    }

    @Transactional(readOnly = true)
    fun obterTemposPorTecnico(inicio: OffsetDateTime?, fim: OffsetDateTime?): List<TempoMedioTecnicoResponse> {
        val agora = OffsetDateTime.now(clock).withOffsetSameInstant(ZoneOffset.UTC)
        val chamados = buscarChamadosNoPeriodo(inicio, fim, agora)
        val pausasPorChamado = carregarPausasAgrupadas(chamados)
        return calcularTemposPorTecnico(chamados, pausasPorChamado)
    }

    @Transactional(readOnly = true)
    fun obterAvaliacoesPorTecnico(inicio: OffsetDateTime?, fim: OffsetDateTime?): List<AvaliacaoTecnicoResponse> {
        val agora = OffsetDateTime.now(clock).withOffsetSameInstant(ZoneOffset.UTC)
        return calcularAvaliacoesPorTecnico(buscarChamadosNoPeriodo(inicio, fim, agora))
    }

    private fun buscarChamadosNoPeriodo(
        inicio: OffsetDateTime?,
        fim: OffsetDateTime?,
        agora: OffsetDateTime
    ): List<Chamado> {
        val spec = ChamadoSpecification.comFiltros(
            ChamadoFiltro(abertoInicio = inicio, abertoFim = fim),
            agora
        )
        return chamadoRepository.findAll(spec)
    }

    private fun carregarPausasAgrupadas(chamados: List<Chamado>): Map<Long, List<ChamadoPausa>> {
        val ids = chamados.mapNotNull { it.id }
        if (ids.isEmpty()) return emptyMap()
        return chamadoPausaRepository.findAllByChamadoIdIn(ids).groupBy { requireNotNull(it.chamado.id) }
    }

    private fun calcularTotais(chamados: List<Chamado>): TotaisPeriodoResponse {
        val contagemStatus = chamados.groupingBy { it.status }.eachCount()
        val porStatus = StatusChamado.entries.map { status ->
            TotalPorStatusResponse(
                status = status,
                total = (contagemStatus[status] ?: 0).toLong()
            )
        }

        val porCategoria = chamados
            .groupBy { requireNotNull(it.categoria.id) to it.categoria.nome }
            .map { (chave, lista) ->
                TotalPorCategoriaResponse(
                    categoriaId = chave.first,
                    categoriaNome = chave.second,
                    total = lista.size.toLong()
                )
            }
            .sortedByDescending { it.total }

        return TotaisPeriodoResponse(
            totalChamados = chamados.size.toLong(),
            porStatus = porStatus,
            porCategoria = porCategoria
        )
    }

    private fun calcularSla(chamados: List<Chamado>, agora: OffsetDateTime): SlaResumoResponse {
        val resolvidos = chamados.filter {
            it.resolvidoEm != null && (it.status == StatusChamado.RESOLVIDO || it.status == StatusChamado.FECHADO)
        }
        val dentroSla = resolvidos.count { chamado ->
            val resolvidoEm = requireNotNull(chamado.resolvidoEm)
            !resolvidoEm.isAfter(chamado.prazoSolucao)
        }

        val percentual = if (resolvidos.isEmpty()) {
            0.0
        } else {
            arredondar((dentroSla.toDouble() / resolvidos.size.toDouble()) * 100.0)
        }

        val atrasados = chamados
            .filter { chamadoSlaService.estaAtrasado(it, agora) }
            .sortedBy { it.prazoSolucao }
            .map { ChamadoResumoResponse.from(it, atrasado = true) }

        return SlaResumoResponse(
            totalResolvidos = resolvidos.size.toLong(),
            resolvidosDentroSla = dentroSla.toLong(),
            percentualDentroSla = percentual,
            totalAtrasados = atrasados.size.toLong(),
            atrasados = atrasados
        )
    }

    private fun calcularTemposPorTecnico(
        chamados: List<Chamado>,
        pausasPorChamado: Map<Long, List<ChamadoPausa>>
    ): List<TempoMedioTecnicoResponse> {
        return chamados
            .filter { it.responsavel != null }
            .groupBy {
                val resp = requireNotNull(it.responsavel)
                requireNotNull(resp.id) to resp.nome
            }
            .map { (tecnico, lista) ->
                val temposPrimeiraRespostaHoras = lista.mapNotNull { chamado ->
                    chamado.primeiraRespostaEm?.let { primeiraResp ->
                        val segundos = Duration.between(chamado.abertoEm, primeiraResp).seconds.coerceAtLeast(0L)
                        segundos / 3600.0
                    }
                }

                val resolvidos = lista.filter { it.resolvidoEm != null }
                val temposSolucaoHoras = resolvidos.map { chamado ->
                    val resolvidoEm = requireNotNull(chamado.resolvidoEm)
                    val totalBrutoSegundos = Duration.between(chamado.abertoEm, resolvidoEm).seconds
                    val pausasSegundos = pausasPorChamado[chamado.id].orEmpty()
                        .filter { it.fim != null }
                        .sumOf { Duration.between(it.inicio, it.fim).seconds.coerceAtLeast(0L) }
                    val liquidoSegundos = (totalBrutoSegundos - pausasSegundos).coerceAtLeast(0L)
                    liquidoSegundos / 3600.0
                }

                TempoMedioTecnicoResponse(
                    tecnicoId = tecnico.first,
                    tecnicoNome = tecnico.second,
                    totalAtendidos = lista.size.toLong(),
                    totalResolvidos = resolvidos.size.toLong(),
                    tempoMedioPrimeiraRespostaHoras = mediaArredondada(temposPrimeiraRespostaHoras),
                    tempoMedioSolucaoHoras = mediaArredondada(temposSolucaoHoras)
                )
            }
            .sortedBy { it.tecnicoNome }
    }

    private fun calcularAvaliacoesPorTecnico(chamados: List<Chamado>): List<AvaliacaoTecnicoResponse> {
        return chamados
            .filter { it.responsavel != null && it.avaliacaoNota != null }
            .groupBy {
                val resp = requireNotNull(it.responsavel)
                requireNotNull(resp.id) to resp.nome
            }
            .map { (tecnico, lista) ->
                val notas = lista.map { requireNotNull(it.avaliacaoNota).toDouble() }
                AvaliacaoTecnicoResponse(
                    tecnicoId = tecnico.first,
                    tecnicoNome = tecnico.second,
                    totalAvaliacoes = lista.size.toLong(),
                    mediaNota = requireNotNull(mediaArredondada(notas))
                )
            }
            .sortedByDescending { it.mediaNota }
    }

    @Transactional(readOnly = true)
    fun exportarCsv(inicio: OffsetDateTime?, fim: OffsetDateTime?): ByteArray {
        val agora = OffsetDateTime.now(clock).withOffsetSameInstant(ZoneOffset.UTC)
        val chamados = buscarChamadosNoPeriodo(inicio, fim, agora).sortedByDescending { it.abertoEm }

        val sb = StringBuilder()
        sb.append('\uFEFF') // BOM UTF-8 para abertura correta de acentos no Excel
        sb.appendLine(
            "numero,titulo,status,categoria,prioridade,solicitante,responsavel,aberto_em,prazo_solucao,primeira_resposta_em,resolvido_em,fechado_em,dentro_sla,atrasado,avaliacao_nota"
        )

        chamados.forEach { chamado ->
            val atrasado = chamadoSlaService.estaAtrasado(chamado, agora)
            val dentroSla = when {
                chamado.resolvidoEm != null -> if (!chamado.resolvidoEm!!.isAfter(chamado.prazoSolucao)) "SIM" else "NAO"
                else -> ""
            }
            val linha = listOf(
                chamado.numero,
                chamado.titulo,
                chamado.status.name,
                chamado.categoria.nome,
                chamado.prioridade.nome,
                chamado.solicitante.nome,
                chamado.responsavel?.nome.orEmpty(),
                formatarDataSaoPaulo(chamado.abertoEm),
                formatarDataSaoPaulo(chamado.prazoSolucao),
                formatarDataSaoPaulo(chamado.primeiraRespostaEm),
                formatarDataSaoPaulo(chamado.resolvidoEm),
                formatarDataSaoPaulo(chamado.fechadoEm),
                dentroSla,
                if (atrasado) "SIM" else "NAO",
                chamado.avaliacaoNota?.toString().orEmpty()
            ).joinToString(",") { escaparCsv(it) }
            sb.appendLine(linha)
        }

        return sb.toString().toByteArray(StandardCharsets.UTF_8)
    }

    private fun mediaArredondada(valores: List<Double>): Double? {
        if (valores.isEmpty()) return null
        return arredondar(valores.average())
    }

    private fun arredondar(valor: Double): Double =
        BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP).toDouble()

    private fun formatarDataSaoPaulo(data: OffsetDateTime?): String =
        data?.atZoneSameInstant(FUSO_SAO_PAULO)?.format(FORMATO_DATA_CSV).orEmpty()

    private fun escaparCsv(valor: String): String {
        val precisaAspas = valor.contains(',') || valor.contains('"') || valor.contains('\n') || valor.contains('\r')
        return if (precisaAspas) {
            "\"${valor.replace("\"", "\"\"")}\""
        } else {
            valor
        }
    }

    companion object {
        private val FUSO_SAO_PAULO: ZoneId = ZoneId.of("America/Sao_Paulo")
        private val FORMATO_DATA_CSV: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    }
}

package com.br.hobi.portal.dto.indicadores

import com.br.hobi.portal.domain.enums.StatusChamado
import com.br.hobi.portal.dto.chamado.ChamadoResumoResponse

data class TotalPorStatusResponse(
    val status: StatusChamado,
    val total: Long
)

data class TotalPorCategoriaResponse(
    val categoriaId: Long,
    val categoriaNome: String,
    val total: Long
)

data class TotaisPeriodoResponse(
    val totalChamados: Long,
    val porStatus: List<TotalPorStatusResponse>,
    val porCategoria: List<TotalPorCategoriaResponse>
)

data class SlaResumoResponse(
    val totalResolvidos: Long,
    val resolvidosDentroSla: Long,
    val percentualDentroSla: Double,
    val totalAtrasados: Long,
    val atrasados: List<ChamadoResumoResponse>
)

data class TempoMedioTecnicoResponse(
    val tecnicoId: Long,
    val tecnicoNome: String,
    val totalAtendidos: Long,
    val totalResolvidos: Long,
    val tempoMedioPrimeiraRespostaHoras: Double?,
    val tempoMedioSolucaoHoras: Double?
)

data class AvaliacaoTecnicoResponse(
    val tecnicoId: Long,
    val tecnicoNome: String,
    val totalAvaliacoes: Long,
    val mediaNota: Double
)

data class PainelIndicadoresResponse(
    val totais: TotaisPeriodoResponse,
    val sla: SlaResumoResponse,
    val temposPorTecnico: List<TempoMedioTecnicoResponse>,
    val avaliacoesPorTecnico: List<AvaliacaoTecnicoResponse>
)

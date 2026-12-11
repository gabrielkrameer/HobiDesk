package com.br.hobi.portal.controller

import com.br.hobi.portal.dto.indicadores.AvaliacaoTecnicoResponse
import com.br.hobi.portal.dto.indicadores.PainelIndicadoresResponse
import com.br.hobi.portal.dto.indicadores.SlaResumoResponse
import com.br.hobi.portal.dto.indicadores.TempoMedioTecnicoResponse
import com.br.hobi.portal.dto.indicadores.TotaisPeriodoResponse
import com.br.hobi.portal.service.IndicadoresService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.ContentDisposition
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.nio.charset.StandardCharsets
import java.time.OffsetDateTime

@RestController
@RequestMapping("/api/indicadores")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Indicadores", description = "Painel de indicadores e métricas de SLA para o gestor de TI (RF-30 a RF-33)")
class IndicadoresController(
    private val indicadoresService: IndicadoresService
) {

    @GetMapping("/painel")
    @Operation(summary = "Painel completo de indicadores no período (RF-30 a RF-33)")
    fun painel(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) inicio: OffsetDateTime?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) fim: OffsetDateTime?
    ): ResponseEntity<PainelIndicadoresResponse> {
        return ResponseEntity.ok(indicadoresService.obterPainel(inicio, fim))
    }

    @GetMapping("/totais")
    @Operation(summary = "Totais de chamados por status e categoria no período (RF-30)")
    fun totais(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) inicio: OffsetDateTime?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) fim: OffsetDateTime?
    ): ResponseEntity<TotaisPeriodoResponse> {
        return ResponseEntity.ok(indicadoresService.obterTotais(inicio, fim))
    }

    @GetMapping("/sla")
    @Operation(summary = "Percentual de chamados resolvidos dentro do SLA e lista de atrasados (RF-31)")
    fun sla(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) inicio: OffsetDateTime?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) fim: OffsetDateTime?
    ): ResponseEntity<SlaResumoResponse> {
        return ResponseEntity.ok(indicadoresService.obterSla(inicio, fim))
    }

    @GetMapping("/tempos-por-tecnico")
    @Operation(summary = "Tempo médio de primeira resposta e solução por técnico, descontando pausas (RF-32)")
    fun temposPorTecnico(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) inicio: OffsetDateTime?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) fim: OffsetDateTime?
    ): ResponseEntity<List<TempoMedioTecnicoResponse>> {
        return ResponseEntity.ok(indicadoresService.obterTemposPorTecnico(inicio, fim))
    }

    @GetMapping("/avaliacoes-por-tecnico")
    @Operation(summary = "Média das avaliações por técnico (RF-33)")
    fun avaliacoesPorTecnico(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) inicio: OffsetDateTime?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) fim: OffsetDateTime?
    ): ResponseEntity<List<AvaliacaoTecnicoResponse>> {
        return ResponseEntity.ok(indicadoresService.obterAvaliacoesPorTecnico(inicio, fim))
    }

    @GetMapping("/exportar-csv")
    @Operation(summary = "Exportar relatório de chamados e SLA em CSV no período (desafio extra)")
    fun exportarCsv(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) inicio: OffsetDateTime?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) fim: OffsetDateTime?
    ): ResponseEntity<ByteArray> {
        val bytes = indicadoresService.exportarCsv(inicio, fim)
        val disposition = ContentDisposition.attachment()
            .filename("chamados-indicadores.csv", StandardCharsets.UTF_8)
            .build()
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
            .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
            .contentLength(bytes.size.toLong())
            .body(bytes)
    }
}

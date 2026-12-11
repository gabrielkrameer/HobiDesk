package com.br.hobi.portal.controller

import com.br.hobi.portal.domain.enums.StatusChamado
import com.br.hobi.portal.dto.chamado.AbrirChamadoRequest
import com.br.hobi.portal.dto.chamado.AlterarPrioridadeRequest
import com.br.hobi.portal.dto.chamado.CancelarChamadoRequest
import com.br.hobi.portal.dto.chamado.ChamadoDetalheResponse
import com.br.hobi.portal.dto.chamado.ChamadoResumoResponse
import com.br.hobi.portal.dto.chamado.PedirInformacaoRequest
import com.br.hobi.portal.dto.chamado.ReabrirChamadoRequest
import com.br.hobi.portal.dto.chamado.ResolverChamadoRequest
import com.br.hobi.portal.dto.chamado.TransferirChamadoRequest
import com.br.hobi.portal.dto.common.PageResponse
import com.br.hobi.portal.repository.ChamadoFiltro
import com.br.hobi.portal.security.UsuarioPrincipal
import com.br.hobi.portal.service.ChamadoService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springdoc.core.annotations.ParameterObject
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.data.web.PageableDefault
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*
import java.time.OffsetDateTime

@RestController
@RequestMapping("/api/chamados")
@Tag(name = "Chamados", description = "Abertura, consulta e ciclo de vida dos chamados de TI (RF-10 a RF-21)")
class ChamadoController(
    private val chamadoService: ChamadoService
) {

    @PostMapping
    @Operation(summary = "Abrir chamado (RF-10)")
    fun abrir(
        @Valid @RequestBody request: AbrirChamadoRequest,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<ChamadoDetalheResponse> {
        return ResponseEntity.status(HttpStatus.CREATED).body(chamadoService.abrir(request, principal))
    }

    @GetMapping
    @Operation(summary = "Listar chamados com filtros, busca textual (q) e paginação (RF-11)")
    fun listar(
        @RequestParam(required = false) status: StatusChamado?,
        @RequestParam(required = false) categoriaId: Long?,
        @RequestParam(required = false) prioridadeId: Long?,
        @RequestParam(required = false) responsavelId: Long?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) abertoInicio: OffsetDateTime?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) abertoFim: OffsetDateTime?,
        @RequestParam(required = false) atrasados: Boolean?,
        @RequestParam(required = false) q: String?,
        @ParameterObject @PageableDefault(size = 20, sort = ["abertoEm"], direction = Sort.Direction.DESC) pageable: Pageable,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<PageResponse<ChamadoResumoResponse>> {
        val filtro = ChamadoFiltro(
            status = status,
            categoriaId = categoriaId,
            prioridadeId = prioridadeId,
            responsavelId = responsavelId,
            abertoInicio = abertoInicio,
            abertoFim = abertoFim,
            atrasados = atrasados,
            busca = q
        )
        return ResponseEntity.ok(chamadoService.listar(filtro, principal, pageable))
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver detalhe do chamado (RF-12)")
    fun buscarDetalhe(
        @PathVariable id: Long,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<ChamadoDetalheResponse> {
        return ResponseEntity.ok(chamadoService.buscarDetalhe(id, principal))
    }

    @PostMapping("/{id}/assumir")
    @PreAuthorize("hasAnyRole('TECNICO', 'ADMIN')")
    @Operation(summary = "Assumir chamado em aberto (RF-13)")
    fun assumir(
        @PathVariable id: Long,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<ChamadoDetalheResponse> {
        return ResponseEntity.ok(chamadoService.assumir(id, principal))
    }

    @PostMapping("/{id}/transferir")
    @PreAuthorize("hasAnyRole('TECNICO', 'ADMIN')")
    @Operation(summary = "Transferir chamado para outro técnico ativo (RF-14)")
    fun transferir(
        @PathVariable id: Long,
        @Valid @RequestBody request: TransferirChamadoRequest,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<ChamadoDetalheResponse> {
        return ResponseEntity.ok(chamadoService.transferir(id, request, principal))
    }

    @PatchMapping("/{id}/prioridade")
    @PreAuthorize("hasAnyRole('TECNICO', 'ADMIN')")
    @Operation(summary = "Alterar prioridade do chamado com justificativa (RF-15)")
    fun alterarPrioridade(
        @PathVariable id: Long,
        @Valid @RequestBody request: AlterarPrioridadeRequest,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<ChamadoDetalheResponse> {
        return ResponseEntity.ok(chamadoService.alterarPrioridade(id, request, principal))
    }

    @PostMapping("/{id}/pedir-informacao")
    @PreAuthorize("hasAnyRole('TECNICO', 'ADMIN')")
    @Operation(summary = "Pedir informação ao solicitante e pausar SLA (RF-18)")
    fun pedirInformacao(
        @PathVariable id: Long,
        @Valid @RequestBody request: PedirInformacaoRequest,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<ChamadoDetalheResponse> {
        return ResponseEntity.ok(chamadoService.pedirInformacao(id, request, principal))
    }

    @PostMapping("/{id}/resolver")
    @PreAuthorize("hasAnyRole('TECNICO', 'ADMIN')")
    @Operation(summary = "Resolver chamado com descrição da solução (RF-19)")
    fun resolver(
        @PathVariable id: Long,
        @Valid @RequestBody request: ResolverChamadoRequest,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<ChamadoDetalheResponse> {
        return ResponseEntity.ok(chamadoService.resolver(id, request, principal))
    }

    @PostMapping("/{id}/confirmar")
    @PreAuthorize("hasRole('SOLICITANTE')")
    @Operation(summary = "Confirmar solução e fechar chamado (RF-20)")
    fun confirmarSolucao(
        @PathVariable id: Long,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<ChamadoDetalheResponse> {
        return ResponseEntity.ok(chamadoService.confirmarSolucao(id, principal))
    }

    @PostMapping("/{id}/reabrir")
    @PreAuthorize("hasRole('SOLICITANTE')")
    @Operation(summary = "Reabrir chamado resolvido com motivo (RF-20)")
    fun reabrir(
        @PathVariable id: Long,
        @Valid @RequestBody request: ReabrirChamadoRequest,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<ChamadoDetalheResponse> {
        return ResponseEntity.ok(chamadoService.reabrir(id, request, principal))
    }

    @PostMapping("/{id}/cancelar")
    @PreAuthorize("hasRole('SOLICITANTE')")
    @Operation(summary = "Cancelar chamado em aberto com motivo (RF-21)")
    fun cancelar(
        @PathVariable id: Long,
        @Valid @RequestBody request: CancelarChamadoRequest,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<ChamadoDetalheResponse> {
        return ResponseEntity.ok(chamadoService.cancelar(id, request, principal))
    }
}

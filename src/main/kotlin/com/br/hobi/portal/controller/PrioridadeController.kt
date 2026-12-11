package com.br.hobi.portal.controller

import com.br.hobi.portal.dto.common.PageResponse
import com.br.hobi.portal.dto.common.StatusUpdateRequest
import com.br.hobi.portal.dto.prioridade.PrioridadeRequest
import com.br.hobi.portal.dto.prioridade.PrioridadeResponse
import com.br.hobi.portal.service.PrioridadeService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springdoc.core.annotations.ParameterObject
import org.springframework.data.domain.Pageable
import org.springframework.data.web.PageableDefault
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/prioridades")
@Tag(name = "Prioridades", description = "Cadastro de prioridades e prazos de SLA (RF-06)")
class PrioridadeController(
    private val prioridadeService: PrioridadeService
) {

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TECNICO')")
    @Operation(summary = "Listar prioridades paginadas")
    fun listar(
        @RequestParam(required = false) ativo: Boolean?,
        @ParameterObject @PageableDefault(size = 20, sort = ["ordem"]) pageable: Pageable
    ): ResponseEntity<PageResponse<PrioridadeResponse>> {
        return ResponseEntity.ok(prioridadeService.listar(ativo, pageable))
    }

    @GetMapping("/ativas")
    @Operation(summary = "Listar prioridades ativas ordenadas por urgência")
    fun listarAtivas(): ResponseEntity<List<PrioridadeResponse>> {
        return ResponseEntity.ok(prioridadeService.listarAtivas())
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECNICO')")
    @Operation(summary = "Buscar prioridade por ID")
    fun buscarPorId(@PathVariable id: Long): ResponseEntity<PrioridadeResponse> {
        return ResponseEntity.ok(prioridadeService.buscarPorId(id))
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Criar prioridade")
    fun criar(@Valid @RequestBody request: PrioridadeRequest): ResponseEntity<PrioridadeResponse> {
        return ResponseEntity.status(HttpStatus.CREATED).body(prioridadeService.criar(request))
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Atualizar prioridade")
    fun atualizar(
        @PathVariable id: Long,
        @Valid @RequestBody request: PrioridadeRequest
    ): ResponseEntity<PrioridadeResponse> {
        return ResponseEntity.ok(prioridadeService.atualizar(id, request))
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Ativar ou inativar prioridade")
    fun alterarStatus(
        @PathVariable id: Long,
        @Valid @RequestBody request: StatusUpdateRequest
    ): ResponseEntity<PrioridadeResponse> {
        return ResponseEntity.ok(prioridadeService.alterarStatus(id, requireNotNull(request.ativo)))
    }
}

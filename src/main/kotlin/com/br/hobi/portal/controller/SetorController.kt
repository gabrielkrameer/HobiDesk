package com.br.hobi.portal.controller

import com.br.hobi.portal.dto.common.PageResponse
import com.br.hobi.portal.dto.common.StatusUpdateRequest
import com.br.hobi.portal.dto.setor.SetorRequest
import com.br.hobi.portal.dto.setor.SetorResponse
import com.br.hobi.portal.service.SetorService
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
@RequestMapping("/api/setores")
@Tag(name = "Setores", description = "Cadastro de setores (RF-04)")
class SetorController(
    private val setorService: SetorService
) {

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TECNICO')")
    @Operation(summary = "Listar setores paginados")
    fun listar(
        @RequestParam(required = false) ativo: Boolean?,
        @ParameterObject @PageableDefault(size = 20, sort = ["nome"]) pageable: Pageable
    ): ResponseEntity<PageResponse<SetorResponse>> {
        return ResponseEntity.ok(setorService.listar(ativo, pageable))
    }

    @GetMapping("/ativos")
    @Operation(summary = "Listar setores ativos")
    fun listarAtivos(): ResponseEntity<List<SetorResponse>> {
        return ResponseEntity.ok(setorService.listarAtivos())
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECNICO')")
    @Operation(summary = "Buscar setor por ID")
    fun buscarPorId(@PathVariable id: Long): ResponseEntity<SetorResponse> {
        return ResponseEntity.ok(setorService.buscarPorId(id))
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Criar setor")
    fun criar(@Valid @RequestBody request: SetorRequest): ResponseEntity<SetorResponse> {
        return ResponseEntity.status(HttpStatus.CREATED).body(setorService.criar(request))
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Atualizar setor")
    fun atualizar(
        @PathVariable id: Long,
        @Valid @RequestBody request: SetorRequest
    ): ResponseEntity<SetorResponse> {
        return ResponseEntity.ok(setorService.atualizar(id, request))
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Ativar ou inativar setor")
    fun alterarStatus(
        @PathVariable id: Long,
        @Valid @RequestBody request: StatusUpdateRequest
    ): ResponseEntity<SetorResponse> {
        return ResponseEntity.ok(setorService.alterarStatus(id, requireNotNull(request.ativo)))
    }
}

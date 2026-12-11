package com.br.hobi.portal.controller

import com.br.hobi.portal.dto.categoria.CategoriaRequest
import com.br.hobi.portal.dto.categoria.CategoriaResponse
import com.br.hobi.portal.dto.common.PageResponse
import com.br.hobi.portal.dto.common.StatusUpdateRequest
import com.br.hobi.portal.service.CategoriaService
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
@RequestMapping("/api/categorias")
@Tag(name = "Categorias", description = "Cadastro de categorias com prioridade padrão (RF-05)")
class CategoriaController(
    private val categoriaService: CategoriaService
) {

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TECNICO')")
    @Operation(summary = "Listar categorias paginadas")
    fun listar(
        @RequestParam(required = false) ativo: Boolean?,
        @ParameterObject @PageableDefault(size = 20, sort = ["nome"]) pageable: Pageable
    ): ResponseEntity<PageResponse<CategoriaResponse>> {
        return ResponseEntity.ok(categoriaService.listar(ativo, pageable))
    }

    @GetMapping("/ativas")
    @Operation(summary = "Listar categorias ativas disponíveis para abertura de chamado (RN-022)")
    fun listarAtivas(): ResponseEntity<List<CategoriaResponse>> {
        return ResponseEntity.ok(categoriaService.listarAtivasParaAbertura())
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECNICO')")
    @Operation(summary = "Buscar categoria por ID")
    fun buscarPorId(@PathVariable id: Long): ResponseEntity<CategoriaResponse> {
        return ResponseEntity.ok(categoriaService.buscarPorId(id))
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Criar categoria")
    fun criar(@Valid @RequestBody request: CategoriaRequest): ResponseEntity<CategoriaResponse> {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoriaService.criar(request))
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Atualizar categoria")
    fun atualizar(
        @PathVariable id: Long,
        @Valid @RequestBody request: CategoriaRequest
    ): ResponseEntity<CategoriaResponse> {
        return ResponseEntity.ok(categoriaService.atualizar(id, request))
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Ativar ou inativar categoria (RN-022)")
    fun alterarStatus(
        @PathVariable id: Long,
        @Valid @RequestBody request: StatusUpdateRequest
    ): ResponseEntity<CategoriaResponse> {
        return ResponseEntity.ok(categoriaService.alterarStatus(id, requireNotNull(request.ativo)))
    }
}

package com.br.hobi.portal.controller

import com.br.hobi.portal.dto.common.PageResponse
import com.br.hobi.portal.dto.common.StatusUpdateRequest
import com.br.hobi.portal.dto.respostarapida.RespostaRapidaRequest
import com.br.hobi.portal.dto.respostarapida.RespostaRapidaResponse
import com.br.hobi.portal.security.UsuarioPrincipal
import com.br.hobi.portal.service.RespostaRapidaService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springdoc.core.annotations.ParameterObject
import org.springframework.data.domain.Pageable
import org.springframework.data.web.PageableDefault
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/respostas-rapidas")
@PreAuthorize("hasAnyRole('TECNICO', 'ADMIN')")
@Tag(name = "Respostas Rápidas", description = "Templates de respostas rápidas para a equipe de TI (desafio extra)")
class RespostaRapidaController(
    private val respostaRapidaService: RespostaRapidaService
) {

    @GetMapping("/ativas")
    @Operation(summary = "Listar respostas rápidas ativas (globais + categoria opcional)")
    fun listarAtivas(
        @RequestParam(required = false) categoriaId: Long?
    ): ResponseEntity<List<RespostaRapidaResponse>> {
        return ResponseEntity.ok(respostaRapidaService.listarAtivasParaAtendimento(categoriaId))
    }

    @GetMapping
    @Operation(summary = "Listar todas as respostas rápidas paginadas")
    fun listar(
        @RequestParam(required = false) ativo: Boolean?,
        @ParameterObject @PageableDefault(size = 20, sort = ["titulo"]) pageable: Pageable
    ): ResponseEntity<PageResponse<RespostaRapidaResponse>> {
        return ResponseEntity.ok(respostaRapidaService.listar(ativo, pageable))
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar resposta rápida por ID")
    fun buscarPorId(@PathVariable id: Long): ResponseEntity<RespostaRapidaResponse> {
        return ResponseEntity.ok(respostaRapidaService.buscarPorId(id))
    }

    @PostMapping
    @Operation(summary = "Criar nova resposta rápida")
    fun criar(
        @Valid @RequestBody request: RespostaRapidaRequest,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<RespostaRapidaResponse> {
        return ResponseEntity.status(HttpStatus.CREATED).body(respostaRapidaService.criar(request, principal))
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar resposta rápida")
    fun atualizar(
        @PathVariable id: Long,
        @Valid @RequestBody request: RespostaRapidaRequest
    ): ResponseEntity<RespostaRapidaResponse> {
        return ResponseEntity.ok(respostaRapidaService.atualizar(id, request))
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Ativar ou inativar resposta rápida")
    fun alterarStatus(
        @PathVariable id: Long,
        @Valid @RequestBody request: StatusUpdateRequest
    ): ResponseEntity<RespostaRapidaResponse> {
        return ResponseEntity.ok(respostaRapidaService.alterarStatus(id, requireNotNull(request.ativo)))
    }
}

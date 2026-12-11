package com.br.hobi.portal.controller

import com.br.hobi.portal.dto.aviso.AvisoRequest
import com.br.hobi.portal.dto.aviso.AvisoResponse
import com.br.hobi.portal.dto.common.PageResponse
import com.br.hobi.portal.dto.common.StatusUpdateRequest
import com.br.hobi.portal.security.UsuarioPrincipal
import com.br.hobi.portal.service.AvisoService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springdoc.core.annotations.ParameterObject
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.data.web.PageableDefault
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/avisos")
@Tag(name = "Avisos", description = "Painel de avisos de manutenção e incidentes ativos (desafio extra)")
class AvisoController(
    private val avisoService: AvisoService
) {

    @GetMapping("/ativos")
    @Operation(summary = "Listar avisos ativos no momento (exibidos no topo do App e Web; filtro opcional por categoria)")
    fun listarAtivos(
        @RequestParam(required = false) categoriaId: Long?
    ): ResponseEntity<List<AvisoResponse>> {
        return ResponseEntity.ok(avisoService.listarAtivosNoMomento(categoriaId))
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TECNICO')")
    @Operation(summary = "Listar todos os avisos paginados")
    fun listar(
        @RequestParam(required = false) ativo: Boolean?,
        @ParameterObject @PageableDefault(size = 20, sort = ["inicioEm"], direction = Sort.Direction.DESC) pageable: Pageable
    ): ResponseEntity<PageResponse<AvisoResponse>> {
        return ResponseEntity.ok(avisoService.listar(ativo, pageable))
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECNICO')")
    @Operation(summary = "Buscar aviso por ID")
    fun buscarPorId(@PathVariable id: Long): ResponseEntity<AvisoResponse> {
        return ResponseEntity.ok(avisoService.buscarPorId(id))
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TECNICO')")
    @Operation(summary = "Publicar novo aviso de incidente, manutenção ou informativo")
    fun criar(
        @Valid @RequestBody request: AvisoRequest,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<AvisoResponse> {
        return ResponseEntity.status(HttpStatus.CREATED).body(avisoService.criar(request, principal))
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECNICO')")
    @Operation(summary = "Atualizar aviso existente")
    fun atualizar(
        @PathVariable id: Long,
        @Valid @RequestBody request: AvisoRequest
    ): ResponseEntity<AvisoResponse> {
        return ResponseEntity.ok(avisoService.atualizar(id, request))
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECNICO')")
    @Operation(summary = "Ativar ou encerrar aviso manualmente")
    fun alterarStatus(
        @PathVariable id: Long,
        @Valid @RequestBody request: StatusUpdateRequest
    ): ResponseEntity<AvisoResponse> {
        return ResponseEntity.ok(avisoService.alterarStatus(id, requireNotNull(request.ativo)))
    }
}

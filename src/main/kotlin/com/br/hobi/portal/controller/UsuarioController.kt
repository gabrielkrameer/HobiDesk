package com.br.hobi.portal.controller

import com.br.hobi.portal.domain.enums.PerfilUsuario
import com.br.hobi.portal.dto.common.PageResponse
import com.br.hobi.portal.dto.common.StatusUpdateRequest
import com.br.hobi.portal.dto.usuario.AtualizarUsuarioRequest
import com.br.hobi.portal.dto.usuario.CriarUsuarioRequest
import com.br.hobi.portal.dto.usuario.RedefinirSenhaRequest
import com.br.hobi.portal.dto.usuario.UsuarioResponse
import com.br.hobi.portal.dto.usuario.UsuarioResumoResponse
import com.br.hobi.portal.service.UsuarioService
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
@RequestMapping("/api/usuarios")
@Tag(name = "Usuários", description = "Cadastro de usuários e perfis (RF-03)")
class UsuarioController(
    private val usuarioService: UsuarioService
) {

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Listar usuários paginados com filtros opcionais")
    fun listar(
        @RequestParam(required = false) perfil: PerfilUsuario?,
        @RequestParam(required = false) ativo: Boolean?,
        @ParameterObject @PageableDefault(size = 20, sort = ["nome"]) pageable: Pageable
    ): ResponseEntity<PageResponse<UsuarioResponse>> {
        return ResponseEntity.ok(usuarioService.listar(perfil, ativo, pageable))
    }

    @GetMapping("/tecnicos-ativos")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECNICO')")
    @Operation(summary = "Listar técnicos e admins ativos (para filtros e transferência)")
    fun listarTecnicosAtivos(): ResponseEntity<List<UsuarioResumoResponse>> {
        return ResponseEntity.ok(usuarioService.listarTecnicosAtivos())
    }

    @GetMapping("/solicitantes-ativos")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECNICO')")
    @Operation(summary = "Listar solicitantes ativos (para abertura em nome de colaborador)")
    fun listarSolicitantesAtivos(): ResponseEntity<List<UsuarioResumoResponse>> {
        return ResponseEntity.ok(usuarioService.listarSolicitantesAtivos())
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Buscar usuário por ID")
    fun buscarPorId(@PathVariable id: Long): ResponseEntity<UsuarioResponse> {
        return ResponseEntity.ok(usuarioService.buscarPorId(id))
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Criar usuário")
    fun criar(@Valid @RequestBody request: CriarUsuarioRequest): ResponseEntity<UsuarioResponse> {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.criar(request))
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Atualizar usuário")
    fun atualizar(
        @PathVariable id: Long,
        @Valid @RequestBody request: AtualizarUsuarioRequest
    ): ResponseEntity<UsuarioResponse> {
        return ResponseEntity.ok(usuarioService.atualizar(id, request))
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Ativar ou inativar usuário (RN-021)")
    fun alterarStatus(
        @PathVariable id: Long,
        @Valid @RequestBody request: StatusUpdateRequest
    ): ResponseEntity<UsuarioResponse> {
        return ResponseEntity.ok(usuarioService.alterarStatus(id, requireNotNull(request.ativo)))
    }

    @PatchMapping("/{id}/senha")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Redefinir senha de usuário")
    fun redefinirSenha(
        @PathVariable id: Long,
        @Valid @RequestBody request: RedefinirSenhaRequest
    ): ResponseEntity<Void> {
        usuarioService.redefinirSenha(id, request)
        return ResponseEntity.noContent().build()
    }
}

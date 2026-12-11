package com.br.hobi.portal.controller

import com.br.hobi.portal.dto.auth.AlterarSenhaRequest
import com.br.hobi.portal.dto.auth.LoginRequest
import com.br.hobi.portal.dto.auth.LoginResponse
import com.br.hobi.portal.dto.auth.UsuarioLogadoResponse
import com.br.hobi.portal.security.UsuarioPrincipal
import com.br.hobi.portal.service.AuthService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/auth")
@Tag(name = "AutenticaÃ§Ã£o", description = "Login JWT e gerenciamento da prÃ³pria senha (RF-01, RF-02)")
class AuthController(
    private val authService: AuthService
) {

    @PostMapping("/login")
    @Operation(summary = "Autenticar usuÃ¡rio com e-mail e senha (RF-01)")
    fun login(@Valid @RequestBody request: LoginRequest): ResponseEntity<LoginResponse> {
        return ResponseEntity.ok(authService.login(request))
    }

    @GetMapping("/me")
    @Operation(summary = "Consultar dados do usuÃ¡rio autenticado")
    fun me(@AuthenticationPrincipal principal: UsuarioPrincipal): ResponseEntity<UsuarioLogadoResponse> {
        return ResponseEntity.ok(authService.buscarUsuarioLogado(principal.id))
    }

    @PatchMapping("/senha")
    @Operation(summary = "Alterar a prÃ³pria senha (RF-02)")
    fun alterarSenha(
        @AuthenticationPrincipal principal: UsuarioPrincipal,
        @Valid @RequestBody request: AlterarSenhaRequest
    ): ResponseEntity<Void> {
        authService.alterarPropriaSenha(principal.id, request)
        return ResponseEntity.noContent().build()
    }
}

package com.br.hobi.portal.dto.auth

import com.br.hobi.portal.domain.enums.PerfilUsuario
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class LoginRequest(
    @field:NotBlank(message = "E-mail Ã© obrigatÃ³rio")
    @field:Email(message = "E-mail invÃ¡lido")
    val email: String,

    @field:NotBlank(message = "Senha Ã© obrigatÃ³ria")
    val senha: String
)

data class UsuarioLogadoResponse(
    val id: Long,
    val nome: String,
    val email: String,
    val perfil: PerfilUsuario,
    val setorId: Long,
    val setorNome: String
)

data class LoginResponse(
    val token: String,
    val tipo: String = "Bearer",
    val expiraEmSegundos: Long,
    val usuario: UsuarioLogadoResponse
)

data class AlterarSenhaRequest(
    @field:NotBlank(message = "Senha atual Ã© obrigatÃ³ria")
    val senhaAtual: String,

    @field:NotBlank(message = "Nova senha Ã© obrigatÃ³ria")
    @field:Size(min = 6, max = 100, message = "Nova senha deve ter entre 6 e 100 caracteres")
    val novaSenha: String
)

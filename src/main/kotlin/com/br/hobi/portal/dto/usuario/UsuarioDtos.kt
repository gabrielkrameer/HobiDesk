package com.br.hobi.portal.dto.usuario

import com.br.hobi.portal.domain.entity.Usuario
import com.br.hobi.portal.domain.enums.PerfilUsuario
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.time.OffsetDateTime

data class CriarUsuarioRequest(
    @field:NotBlank(message = "Nome é obrigatório")
    @field:Size(max = 120, message = "Nome deve ter no máximo 120 caracteres")
    val nome: String,

    @field:NotBlank(message = "E-mail é obrigatório")
    @field:Email(message = "E-mail inválido")
    @field:Size(max = 160, message = "E-mail deve ter no máximo 160 caracteres")
    val email: String,

    @field:NotBlank(message = "Senha é obrigatória")
    @field:Size(min = 6, max = 100, message = "Senha deve ter entre 6 e 100 caracteres")
    val senha: String,

    @field:NotNull(message = "Perfil é obrigatório")
    val perfil: PerfilUsuario?,

    @field:NotNull(message = "Setor é obrigatório")
    val setorId: Long?
)

data class AtualizarUsuarioRequest(
    @field:NotBlank(message = "Nome é obrigatório")
    @field:Size(max = 120, message = "Nome deve ter no máximo 120 caracteres")
    val nome: String,

    @field:NotBlank(message = "E-mail é obrigatório")
    @field:Email(message = "E-mail inválido")
    @field:Size(max = 160, message = "E-mail deve ter no máximo 160 caracteres")
    val email: String,

    @field:NotNull(message = "Perfil é obrigatório")
    val perfil: PerfilUsuario?,

    @field:NotNull(message = "Setor é obrigatório")
    val setorId: Long?
)

data class RedefinirSenhaRequest(
    @field:NotBlank(message = "Nova senha é obrigatória")
    @field:Size(min = 6, max = 100, message = "Nova senha deve ter entre 6 e 100 caracteres")
    val novaSenha: String
)

data class UsuarioResponse(
    val id: Long,
    val nome: String,
    val email: String,
    val perfil: PerfilUsuario,
    val setorId: Long,
    val setorNome: String,
    val ativo: Boolean,
    val criadoEm: OffsetDateTime
) {
    companion object {
        fun from(usuario: Usuario): UsuarioResponse = UsuarioResponse(
            id = requireNotNull(usuario.id),
            nome = usuario.nome,
            email = usuario.email,
            perfil = usuario.perfil,
            setorId = requireNotNull(usuario.setor.id),
            setorNome = usuario.setor.nome,
            ativo = usuario.ativo,
            criadoEm = usuario.criadoEm
        )
    }
}

data class UsuarioResumoResponse(
    val id: Long,
    val nome: String,
    val email: String,
    val perfil: PerfilUsuario,
    val setorNome: String
) {
    companion object {
        fun from(usuario: Usuario): UsuarioResumoResponse = UsuarioResumoResponse(
            id = requireNotNull(usuario.id),
            nome = usuario.nome,
            email = usuario.email,
            perfil = usuario.perfil,
            setorNome = usuario.setor.nome
        )
    }
}

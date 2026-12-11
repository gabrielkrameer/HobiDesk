package com.br.hobi.portal.security

import com.br.hobi.portal.domain.entity.Usuario
import com.br.hobi.portal.domain.enums.PerfilUsuario
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetails

class UsuarioPrincipal(
    val id: Long,
    val nome: String,
    val email: String,
    private val senhaHash: String,
    val perfil: PerfilUsuario,
    val ativo: Boolean
) : UserDetails {

    override fun getAuthorities(): Collection<GrantedAuthority> =
        listOf(SimpleGrantedAuthority("ROLE_${perfil.name}"))

    override fun getPassword(): String = senhaHash

    override fun getUsername(): String = email

    override fun isAccountNonExpired(): Boolean = true

    override fun isAccountNonLocked(): Boolean = true

    override fun isCredentialsNonExpired(): Boolean = true

    override fun isEnabled(): Boolean = ativo

    companion object {
        fun from(usuario: Usuario): UsuarioPrincipal = UsuarioPrincipal(
            id = requireNotNull(usuario.id) { "UsuÃ¡rio sem ID persistido" },
            nome = usuario.nome,
            email = usuario.email,
            senhaHash = usuario.senhaHash,
            perfil = usuario.perfil,
            ativo = usuario.ativo
        )
    }
}

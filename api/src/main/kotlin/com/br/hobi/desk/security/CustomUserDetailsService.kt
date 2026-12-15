package com.br.hobi.desk.security

import com.br.hobi.desk.repository.UsuarioRepository
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service

@Service
class CustomUserDetailsService(
    private val usuarioRepository: UsuarioRepository
) : UserDetailsService {

    override fun loadUserByUsername(username: String): UserDetails {
        val usuario = usuarioRepository.findByEmailIgnoreCase(username)
            .orElseThrow { UsernameNotFoundException("UsuÃ¡rio nÃ£o encontrado: $username") }
        return UsuarioPrincipal.from(usuario)
    }
}

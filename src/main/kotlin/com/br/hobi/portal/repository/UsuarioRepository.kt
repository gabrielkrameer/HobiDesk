package com.br.hobi.portal.repository

import com.br.hobi.portal.domain.entity.Usuario
import com.br.hobi.portal.domain.enums.PerfilUsuario
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface UsuarioRepository : JpaRepository<Usuario, Long> {
    fun findByEmailIgnoreCase(email: String): Optional<Usuario>
    fun existsByEmailIgnoreCase(email: String): Boolean
    fun existsByEmailIgnoreCaseAndIdNot(email: String, id: Long): Boolean
    fun findAllByPerfil(perfil: PerfilUsuario, pageable: Pageable): Page<Usuario>
    fun findAllByAtivo(ativo: Boolean, pageable: Pageable): Page<Usuario>
    fun findAllByPerfilAndAtivo(perfil: PerfilUsuario, ativo: Boolean, pageable: Pageable): Page<Usuario>
    fun findAllByPerfilAndAtivoTrueOrderByNomeAsc(perfil: PerfilUsuario): List<Usuario>
    fun findAllByPerfilInAndAtivoTrueOrderByNomeAsc(perfis: Collection<PerfilUsuario>): List<Usuario>
}

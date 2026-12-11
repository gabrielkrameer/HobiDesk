package com.br.hobi.desk.service

import com.br.hobi.desk.domain.entity.Setor
import com.br.hobi.desk.domain.entity.Usuario
import com.br.hobi.desk.domain.enums.PerfilUsuario
import com.br.hobi.desk.dto.auth.AlterarSenhaRequest
import com.br.hobi.desk.dto.auth.LoginRequest
import com.br.hobi.desk.exception.BusinessRuleException
import com.br.hobi.desk.exception.UnauthorizedException
import com.br.hobi.desk.repository.UsuarioRepository
import com.br.hobi.desk.security.JwtService
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.Optional

@ExtendWith(MockKExtension::class)
class AuthServiceTest {

    @MockK
    lateinit var usuarioRepository: UsuarioRepository

    @MockK
    lateinit var passwordEncoder: PasswordEncoder

    @MockK
    lateinit var jwtService: JwtService

    @InjectMockKs
    lateinit var authService: AuthService

    private fun criarUsuario(ativo: Boolean = true): Usuario {
        val setor = Setor(id = 1L, nome = "TI", ativo = true)
        return Usuario(
            id = 10L,
            nome = "Maria Silva",
            email = "maria@hobidesk.com",
            senhaHash = "\$2a\$10\$hash",
            perfil = PerfilUsuario.SOLICITANTE,
            setor = setor,
            ativo = ativo
        )
    }

    @Test
    fun `RF-01 login vÃ¡lido devolve token JWT e perfil do usuÃ¡rio`() {
        val usuario = criarUsuario(ativo = true)
        every { usuarioRepository.findByEmailIgnoreCase("maria@hobidesk.com") } returns Optional.of(usuario)
        every { passwordEncoder.matches("123456", usuario.senhaHash) } returns true
        every { jwtService.gerarToken(usuario) } returns "jwt-token-valido"
        every { jwtService.expiracaoEmSegundos() } returns 28800L

        val response = authService.login(LoginRequest("maria@hobidesk.com", "123456"))

        assertEquals("jwt-token-valido", response.token)
        assertEquals("Bearer", response.tipo)
        assertEquals(28800L, response.expiraEmSegundos)
        assertEquals(PerfilUsuario.SOLICITANTE, response.usuario.perfil)
        assertEquals("TI", response.usuario.setorNome)
    }

    @Test
    fun `RF-01 login com senha invÃ¡lida lanÃ§a UnauthorizedException`() {
        val usuario = criarUsuario(ativo = true)
        every { usuarioRepository.findByEmailIgnoreCase("maria@hobidesk.com") } returns Optional.of(usuario)
        every { passwordEncoder.matches("errada", usuario.senhaHash) } returns false

        assertThrows(UnauthorizedException::class.java) {
            authService.login(LoginRequest("maria@hobidesk.com", "errada"))
        }
    }

    @Test
    fun `RN-021 usuÃ¡rio inativo nÃ£o faz login`() {
        val usuarioInativo = criarUsuario(ativo = false)
        every { usuarioRepository.findByEmailIgnoreCase("maria@hobidesk.com") } returns Optional.of(usuarioInativo)
        every { passwordEncoder.matches("123456", usuarioInativo.senhaHash) } returns true

        val ex = assertThrows(BusinessRuleException::class.java) {
            authService.login(LoginRequest("maria@hobidesk.com", "123456"))
        }

        assertEquals("RN-021", ex.codigo)
    }

    @Test
    fun `RF-02 alterar prÃ³pria senha atualiza hash com BCrypt`() {
        val usuario = criarUsuario(ativo = true)
        every { usuarioRepository.findById(10L) } returns Optional.of(usuario)
        every { passwordEncoder.matches("123456", usuario.senhaHash) } returns true
        every { passwordEncoder.encode("novaSenha123") } returns "\$2a\$10\$novoHash"
        every { usuarioRepository.save(usuario) } returns usuario

        authService.alterarPropriaSenha(10L, AlterarSenhaRequest("123456", "novaSenha123"))

        assertEquals("\$2a\$10\$novoHash", usuario.senhaHash)
        verify(exactly = 1) { usuarioRepository.save(usuario) }
    }

    @Test
    fun `RF-02 alterar prÃ³pria senha falha se senha atual estiver incorreta`() {
        val usuario = criarUsuario(ativo = true)
        every { usuarioRepository.findById(10L) } returns Optional.of(usuario)
        every { passwordEncoder.matches("errada", usuario.senhaHash) } returns false

        assertThrows(UnauthorizedException::class.java) {
            authService.alterarPropriaSenha(10L, AlterarSenhaRequest("errada", "novaSenha123"))
        }
    }
}

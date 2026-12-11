package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Setor
import com.br.hobi.portal.domain.entity.Usuario
import com.br.hobi.portal.domain.enums.PerfilUsuario
import com.br.hobi.portal.dto.usuario.CriarUsuarioRequest
import com.br.hobi.portal.exception.BusinessRuleException
import com.br.hobi.portal.exception.ConflictException
import com.br.hobi.portal.repository.ChamadoRepository
import com.br.hobi.portal.repository.SetorRepository
import com.br.hobi.portal.repository.UsuarioRepository
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.Optional

@ExtendWith(MockKExtension::class)
class UsuarioServiceTest {

    @MockK
    lateinit var usuarioRepository: UsuarioRepository

    @MockK
    lateinit var setorRepository: SetorRepository

    @MockK
    lateinit var chamadoRepository: ChamadoRepository

    @MockK
    lateinit var passwordEncoder: PasswordEncoder

    @InjectMockKs
    lateinit var usuarioService: UsuarioService

    @Test
    fun `RF-03 cria usuário com senha criptografada em BCrypt`() {
        val setor = Setor(id = 1L, nome = "TI", ativo = true)
        every { usuarioRepository.existsByEmailIgnoreCase("joao@hobiportal.com") } returns false
        every { setorRepository.findById(1L) } returns Optional.of(setor)
        every { passwordEncoder.encode("senha123") } returns "hash-bcrypt"
        every { usuarioRepository.save(any()) } answers {
            val u = firstArg<Usuario>()
            Usuario(
                id = 7L,
                nome = u.nome,
                email = u.email,
                senhaHash = u.senhaHash,
                perfil = u.perfil,
                setor = u.setor,
                ativo = u.ativo
            )
        }

        val response = usuarioService.criar(
            CriarUsuarioRequest(
                nome = "João Técnico",
                email = "JOAO@hobiportal.com",
                senha = "senha123",
                perfil = PerfilUsuario.TECNICO,
                setorId = 1L
            )
        )

        assertEquals(7L, response.id)
        assertEquals("joao@hobiportal.com", response.email)
        assertEquals(PerfilUsuario.TECNICO, response.perfil)
        assertTrue(response.ativo)
    }

    @Test
    fun `RF-03 impede cadastro com e-mail duplicado`() {
        every { usuarioRepository.existsByEmailIgnoreCase("admin@hobiportal.com") } returns true

        assertThrows(ConflictException::class.java) {
            usuarioService.criar(
                CriarUsuarioRequest(
                    nome = "Outro Admin",
                    email = "admin@hobiportal.com",
                    senha = "senha123",
                    perfil = PerfilUsuario.ADMIN,
                    setorId = 1L
                )
            )
        }
    }

    @Test
    fun `RN-021 impede inativar técnico que possui chamados em andamento`() {
        val setor = Setor(id = 1L, nome = "TI", ativo = true)
        val tecnico = Usuario(
            id = 2L,
            nome = "Carlos",
            email = "carlos@hobiportal.com",
            senhaHash = "hash",
            perfil = PerfilUsuario.TECNICO,
            setor = setor,
            ativo = true
        )
        every { usuarioRepository.findById(2L) } returns Optional.of(tecnico)
        every {
            chamadoRepository.existsByResponsavelIdAndStatusIn(2L, UsuarioService.STATUS_EM_ANDAMENTO)
        } returns true

        val ex = assertThrows(BusinessRuleException::class.java) {
            usuarioService.alterarStatus(2L, false)
        }

        assertEquals("RN-021", ex.codigo)
    }

    @Test
    fun `RN-021 permite inativar técnico sem chamados em andamento`() {
        val setor = Setor(id = 1L, nome = "TI", ativo = true)
        val tecnico = Usuario(
            id = 2L,
            nome = "Carlos",
            email = "carlos@hobiportal.com",
            senhaHash = "hash",
            perfil = PerfilUsuario.TECNICO,
            setor = setor,
            ativo = true
        )
        every { usuarioRepository.findById(2L) } returns Optional.of(tecnico)
        every {
            chamadoRepository.existsByResponsavelIdAndStatusIn(2L, UsuarioService.STATUS_EM_ANDAMENTO)
        } returns false
        every { usuarioRepository.save(tecnico) } returns tecnico

        val response = usuarioService.alterarStatus(2L, false)

        assertFalse(response.ativo)
    }
}

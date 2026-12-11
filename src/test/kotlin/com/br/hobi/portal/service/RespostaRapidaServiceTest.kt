package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Categoria
import com.br.hobi.portal.domain.entity.Prioridade
import com.br.hobi.portal.domain.entity.RespostaRapida
import com.br.hobi.portal.domain.entity.Setor
import com.br.hobi.portal.domain.entity.Usuario
import com.br.hobi.portal.domain.enums.PerfilUsuario
import com.br.hobi.portal.dto.respostarapida.RespostaRapidaRequest
import com.br.hobi.portal.exception.ConflictException
import com.br.hobi.portal.repository.CategoriaRepository
import com.br.hobi.portal.repository.RespostaRapidaRepository
import com.br.hobi.portal.repository.UsuarioRepository
import com.br.hobi.portal.security.UsuarioPrincipal
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.Optional

class RespostaRapidaServiceTest {

    private lateinit var respostaRapidaRepository: RespostaRapidaRepository
    private lateinit var categoriaRepository: CategoriaRepository
    private lateinit var usuarioRepository: UsuarioRepository
    private lateinit var service: RespostaRapidaService

    private val clock = Clock.fixed(Instant.parse("2027-04-01T14:00:00Z"), ZoneOffset.UTC)
    private val setor = Setor(id = 1L, nome = "TI")
    private val prioridade = Prioridade(id = 1L, nome = "Alta", ordem = 2, horasPrimeiraResposta = 2, horasSolucao = 8)
    private val categoriaRede = Categoria(id = 2L, nome = "Rede", prioridadePadrao = prioridade)
    private val tecnico = Usuario(id = 2L, nome = "Carlos", email = "carlos@hobi.com", senhaHash = "h", perfil = PerfilUsuario.TECNICO, setor = setor)
    private val principalTecnico = UsuarioPrincipal.from(tecnico)

    @BeforeEach
    fun setup() {
        respostaRapidaRepository = mockk()
        categoriaRepository = mockk()
        usuarioRepository = mockk()
        service = RespostaRapidaService(respostaRapidaRepository, categoriaRepository, usuarioRepository, clock)
    }

    @Test
    fun `EXTRA cria resposta rápida vinculada à categoria`() {
        every { respostaRapidaRepository.existsByTituloIgnoreCase("Testar cabo") } returns false
        every { categoriaRepository.findById(2L) } returns Optional.of(categoriaRede)
        every { usuarioRepository.findById(2L) } returns Optional.of(tecnico)
        every { respostaRapidaRepository.save(any()) } answers {
            val r = firstArg<RespostaRapida>()
            RespostaRapida(
                id = 1L,
                titulo = r.titulo,
                conteudo = r.conteudo,
                categoria = r.categoria,
                ativo = r.ativo,
                criadoPor = r.criadoPor,
                criadoEm = r.criadoEm
            )
        }

        val response = service.criar(
            RespostaRapidaRequest(titulo = "Testar cabo", conteudo = "Verifique o cabo de rede.", categoriaId = 2L),
            principalTecnico
        )

        assertEquals(1L, response.id)
        assertEquals("Rede", response.categoriaNome)
        assertTrue(response.ativo)
    }

    @Test
    fun `EXTRA impede criar resposta rápida com título duplicado`() {
        every { respostaRapidaRepository.existsByTituloIgnoreCase("Testar cabo") } returns true

        assertThrows(ConflictException::class.java) {
            service.criar(
                RespostaRapidaRequest(titulo = "Testar cabo", conteudo = "Outro texto"),
                principalTecnico
            )
        }
    }

    @Test
    fun `EXTRA permite inativar resposta rápida`() {
        val existente = RespostaRapida(id = 1L, titulo = "Padrao", conteudo = "Texto", ativo = true, criadoPor = tecnico)
        every { respostaRapidaRepository.findById(1L) } returns Optional.of(existente)
        every { respostaRapidaRepository.save(existente) } returns existente

        val response = service.alterarStatus(1L, false)

        assertFalse(response.ativo)
    }
}

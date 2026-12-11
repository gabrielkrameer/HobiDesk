package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Categoria
import com.br.hobi.portal.domain.entity.Chamado
import com.br.hobi.portal.domain.entity.Prioridade
import com.br.hobi.portal.domain.entity.Setor
import com.br.hobi.portal.domain.entity.Usuario
import com.br.hobi.portal.domain.enums.PerfilUsuario
import com.br.hobi.portal.domain.enums.StatusChamado
import com.br.hobi.portal.dto.chamado.AvaliarChamadoRequest
import com.br.hobi.portal.dto.chamado.ChamadoDetalheResponse
import com.br.hobi.portal.exception.BusinessRuleException
import com.br.hobi.portal.repository.ChamadoRepository
import com.br.hobi.portal.security.UsuarioPrincipal
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.Optional

class ChamadoAvaliacaoServiceTest {

    private lateinit var chamadoRepository: ChamadoRepository
    private lateinit var chamadoService: ChamadoService
    private lateinit var service: ChamadoAvaliacaoService

    private val agoraInstant = Instant.parse("2027-03-10T20:00:00Z")
    private val agoraUtc = OffsetDateTime.ofInstant(agoraInstant, ZoneOffset.UTC)
    private val clock = Clock.fixed(agoraInstant, ZoneOffset.UTC)

    private val setor = Setor(id = 1L, nome = "TI")
    private val prioridade = Prioridade(id = 1L, nome = "Alta", ordem = 2, horasPrimeiraResposta = 2, horasSolucao = 8)
    private val categoria = Categoria(id = 1L, nome = "Rede", prioridadePadrao = prioridade)
    private val solicitante = Usuario(id = 1L, nome = "Ana", email = "ana@hobi.com", senhaHash = "h", perfil = PerfilUsuario.SOLICITANTE, setor = setor)
    private val tecnico = Usuario(id = 2L, nome = "Carlos", email = "carlos@hobi.com", senhaHash = "h", perfil = PerfilUsuario.TECNICO, setor = setor)
    private val principalSolicitante = UsuarioPrincipal.from(solicitante)
    private val principalTecnico = UsuarioPrincipal.from(tecnico)

    @BeforeEach
    fun setup() {
        chamadoRepository = mockk()
        chamadoService = mockk()
        service = ChamadoAvaliacaoService(chamadoRepository, chamadoService, clock)
    }

    private fun criarChamado(status: StatusChamado, notaExistente: Short? = null): Chamado = Chamado(
        id = 30L,
        numero = "2027-00030",
        titulo = "Acesso VPN",
        descricao = "Liberar VPN",
        status = status,
        categoria = categoria,
        prioridade = prioridade,
        solicitante = solicitante,
        registradoPor = solicitante,
        responsavel = tecnico,
        abertoEm = agoraUtc.minusDays(1),
        prazoPrimeiraResposta = agoraUtc.minusHours(22),
        prazoSolucao = agoraUtc.minusHours(16),
        avaliacaoNota = notaExistente
    )

    @Test
    fun `RN-015 solicitante avalia chamado fechado com nota de 1 a 5`() {
        val chamado = criarChamado(StatusChamado.FECHADO)
        every { chamadoRepository.findById(30L) } returns Optional.of(chamado)
        every { chamadoRepository.save(chamado) } returns chamado
        every { chamadoService.montarDetalhe(chamado, principalSolicitante) } answers {
            ChamadoDetalheResponse.from(chamado, false, emptyList(), emptyList(), emptyList())
        }

        val response = service.avaliar(30L, AvaliarChamadoRequest(nota = 5, comentario = "Atendimento excelente"), principalSolicitante)

        assertEquals(5.toShort(), response.avaliacaoNota)
        assertEquals("Atendimento excelente", response.avaliacaoComentario)
        assertEquals(agoraUtc, response.avaliadoEm)
    }

    @Test
    fun `RN-015 impede avaliação antes de o chamado estar Fechado`() {
        val resolvido = criarChamado(StatusChamado.RESOLVIDO)
        every { chamadoRepository.findById(30L) } returns Optional.of(resolvido)

        val ex = assertThrows(BusinessRuleException::class.java) {
            service.avaliar(30L, AvaliarChamadoRequest(nota = 4), principalSolicitante)
        }

        assertEquals("RN-015", ex.codigo)
    }

    @Test
    fun `RN-015 impede segunda avaliação no mesmo chamado`() {
        val jaAvaliado = criarChamado(StatusChamado.FECHADO, notaExistente = 5)
        every { chamadoRepository.findById(30L) } returns Optional.of(jaAvaliado)

        val ex = assertThrows(BusinessRuleException::class.java) {
            service.avaliar(30L, AvaliarChamadoRequest(nota = 3), principalSolicitante)
        }

        assertEquals("RN-015", ex.codigo)
    }

    @Test
    fun `RN-015 técnico não pode avaliar chamado`() {
        val fechado = criarChamado(StatusChamado.FECHADO)
        every { chamadoRepository.findById(30L) } returns Optional.of(fechado)

        val ex = assertThrows(BusinessRuleException::class.java) {
            service.avaliar(30L, AvaliarChamadoRequest(nota = 5), principalTecnico)
        }

        assertEquals("RN-015", ex.codigo)
    }
}

package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Categoria
import com.br.hobi.portal.domain.entity.Chamado
import com.br.hobi.portal.domain.entity.ChamadoComentario
import com.br.hobi.portal.domain.entity.ChamadoHistorico
import com.br.hobi.portal.domain.entity.Prioridade
import com.br.hobi.portal.domain.entity.Setor
import com.br.hobi.portal.domain.entity.Usuario
import com.br.hobi.portal.domain.enums.CampoHistorico
import com.br.hobi.portal.domain.enums.PerfilUsuario
import com.br.hobi.portal.domain.enums.StatusChamado
import com.br.hobi.portal.dto.chamado.CriarComentarioRequest
import com.br.hobi.portal.exception.BusinessRuleException
import com.br.hobi.portal.repository.ChamadoComentarioRepository
import com.br.hobi.portal.repository.ChamadoHistoricoRepository
import com.br.hobi.portal.repository.ChamadoRepository
import com.br.hobi.portal.repository.UsuarioRepository
import com.br.hobi.portal.security.UsuarioPrincipal
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.Optional

class ChamadoComentarioServiceTest {

    private lateinit var chamadoRepository: ChamadoRepository
    private lateinit var chamadoComentarioRepository: ChamadoComentarioRepository
    private lateinit var chamadoHistoricoRepository: ChamadoHistoricoRepository
    private lateinit var usuarioRepository: UsuarioRepository
    private lateinit var chamadoSlaService: ChamadoSlaService
    private lateinit var service: ChamadoComentarioService

    private val agoraInstant = Instant.parse("2027-03-10T18:00:00Z")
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
        chamadoComentarioRepository = mockk()
        chamadoHistoricoRepository = mockk()
        usuarioRepository = mockk()
        chamadoSlaService = mockk()

        service = ChamadoComentarioService(
            chamadoRepository = chamadoRepository,
            chamadoComentarioRepository = chamadoComentarioRepository,
            chamadoHistoricoRepository = chamadoHistoricoRepository,
            usuarioRepository = usuarioRepository,
            chamadoSlaService = chamadoSlaService,
            clock = clock
        )
    }

    private fun criarChamado(status: StatusChamado): Chamado = Chamado(
        id = 10L,
        numero = "2027-00010",
        titulo = "Erro no sistema",
        descricao = "Tela travada",
        status = status,
        categoria = categoria,
        prioridade = prioridade,
        solicitante = solicitante,
        registradoPor = solicitante,
        responsavel = tecnico,
        abertoEm = agoraUtc.minusHours(4),
        prazoPrimeiraResposta = agoraUtc.minusHours(2),
        prazoSolucao = agoraUtc.plusHours(4)
    )

    @Test
    fun `RN-010 quando solicitante comenta em chamado Aguardando solicitante, encerra pausa e volta para Em atendimento`() {
        val chamado = criarChamado(StatusChamado.AGUARDANDO_SOLICITANTE)
        every { chamadoRepository.findById(10L) } returns Optional.of(chamado)
        every { usuarioRepository.findById(1L) } returns Optional.of(solicitante)
        every { chamadoComentarioRepository.save(any()) } answers {
            val c = firstArg<ChamadoComentario>()
            ChamadoComentario(id = 1L, chamado = c.chamado, autor = c.autor, texto = c.texto, interno = c.interno, criadoEm = c.criadoEm)
        }
        every { chamadoSlaService.encerrarPausaSeAberta(chamado, agoraUtc) } returns Duration.ofHours(2)
        every { chamadoRepository.save(chamado) } returns chamado
        val histSlot = slot<ChamadoHistorico>()
        every { chamadoHistoricoRepository.save(capture(histSlot)) } answers { firstArg() }

        val response = service.adicionar(10L, CriarComentarioRequest("Patrimônio 12345", interno = true), principalSolicitante)

        assertFalse(response.interno)
        assertEquals(StatusChamado.EM_ATENDIMENTO, chamado.status)
        verify(exactly = 1) { chamadoSlaService.encerrarPausaSeAberta(chamado, agoraUtc) }
        assertEquals(CampoHistorico.STATUS, histSlot.captured.campo)
        assertEquals("AGUARDANDO_SOLICITANTE", histSlot.captured.valorAnterior)
        assertEquals("EM_ATENDIMENTO", histSlot.captured.valorNovo)
    }

    @Test
    fun `RN-016 técnico pode criar comentário interno e solicitante nunca vê comentários internos`() {
        val chamado = criarChamado(StatusChamado.EM_ATENDIMENTO)
        every { chamadoRepository.findById(10L) } returns Optional.of(chamado)
        every { usuarioRepository.findById(2L) } returns Optional.of(tecnico)
        every { chamadoComentarioRepository.save(any()) } answers {
            val c = firstArg<ChamadoComentario>()
            ChamadoComentario(id = 2L, chamado = c.chamado, autor = c.autor, texto = c.texto, interno = c.interno, criadoEm = c.criadoEm)
        }

        val interno = service.adicionar(10L, CriarComentarioRequest("Nota interna do suporte", interno = true), principalTecnico)
        assertTrue(interno.interno)

        val publico = ChamadoComentario(id = 3L, chamado = chamado, autor = tecnico, texto = "Nota pública", interno = false, criadoEm = agoraUtc)
        every { chamadoComentarioRepository.findAllByChamadoIdAndInternoFalseOrderByCriadoEmAsc(10L) } returns listOf(publico)

        val visiveisAoSolicitante = service.listar(10L, principalSolicitante)
        assertEquals(1, visiveisAoSolicitante.size)
        assertFalse(visiveisAoSolicitante.first().interno)
    }

    @Test
    fun `RN-019 chamado Fechado ou Cancelado não aceita comentário`() {
        val fechado = criarChamado(StatusChamado.FECHADO)
        every { chamadoRepository.findById(10L) } returns Optional.of(fechado)

        val ex = assertThrows(BusinessRuleException::class.java) {
            service.adicionar(10L, CriarComentarioRequest("Comentário tardio"), principalSolicitante)
        }

        assertEquals("RN-019", ex.codigo)
    }
}

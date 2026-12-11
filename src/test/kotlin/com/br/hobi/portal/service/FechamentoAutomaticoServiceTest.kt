package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Categoria
import com.br.hobi.portal.domain.entity.Chamado
import com.br.hobi.portal.domain.entity.ChamadoHistorico
import com.br.hobi.portal.domain.entity.Prioridade
import com.br.hobi.portal.domain.entity.Setor
import com.br.hobi.portal.domain.entity.Usuario
import com.br.hobi.portal.domain.enums.CampoHistorico
import com.br.hobi.portal.domain.enums.PerfilUsuario
import com.br.hobi.portal.domain.enums.StatusChamado
import com.br.hobi.portal.repository.ChamadoHistoricoRepository
import com.br.hobi.portal.repository.ChamadoRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

class FechamentoAutomaticoServiceTest {

    private lateinit var chamadoRepository: ChamadoRepository
    private lateinit var chamadoHistoricoRepository: ChamadoHistoricoRepository
    private lateinit var service: FechamentoAutomaticoService

    private val agoraInstant = Instant.parse("2027-03-20T12:00:00Z")
    private val agoraUtc = OffsetDateTime.ofInstant(agoraInstant, ZoneOffset.UTC)
    private val clock = Clock.fixed(agoraInstant, ZoneOffset.UTC)

    @BeforeEach
    fun setup() {
        chamadoRepository = mockk()
        chamadoHistoricoRepository = mockk()
        service = FechamentoAutomaticoService(chamadoRepository, chamadoHistoricoRepository, clock)
    }

    @Test
    fun `RN-012 rotina agendada fecha chamados resolvidos há mais de 7 dias e grava histórico sem usuário`() {
        val setor = Setor(id = 1L, nome = "TI")
        val prioridade = Prioridade(id = 1L, nome = "Média", ordem = 3, horasPrimeiraResposta = 4, horasSolucao = 24)
        val categoria = Categoria(id = 1L, nome = "Impressora", prioridadePadrao = prioridade)
        val solicitante = Usuario(id = 1L, nome = "Ana", email = "ana@hobi.com", senhaHash = "h", perfil = PerfilUsuario.SOLICITANTE, setor = setor)

        val expirado = Chamado(
            id = 77L,
            numero = "2027-00077",
            titulo = "Toner",
            descricao = "Trocar toner",
            status = StatusChamado.RESOLVIDO,
            categoria = categoria,
            prioridade = prioridade,
            solicitante = solicitante,
            registradoPor = solicitante,
            abertoEm = agoraUtc.minusDays(10),
            prazoPrimeiraResposta = agoraUtc.minusDays(10).plusHours(4),
            prazoSolucao = agoraUtc.minusDays(9),
            resolvidoEm = agoraUtc.minusDays(8)
        )

        val limiteEsperado = agoraUtc.minusDays(7)
        every { chamadoRepository.findAllByStatusAndResolvidoEmBefore(StatusChamado.RESOLVIDO, limiteEsperado) } returns listOf(expirado)
        every { chamadoRepository.save(expirado) } returns expirado
        val histSlot = slot<ChamadoHistorico>()
        every { chamadoHistoricoRepository.save(capture(histSlot)) } answers { firstArg() }

        val totalFechados = service.fecharChamadosExpirados()

        assertEquals(1, totalFechados)
        assertEquals(StatusChamado.FECHADO, expirado.status)
        assertEquals(agoraUtc, expirado.fechadoEm)
        assertNull(histSlot.captured.usuario)
        assertEquals(CampoHistorico.STATUS, histSlot.captured.campo)
        assertEquals("RESOLVIDO", histSlot.captured.valorAnterior)
        assertEquals("FECHADO", histSlot.captured.valorNovo)
    }
}

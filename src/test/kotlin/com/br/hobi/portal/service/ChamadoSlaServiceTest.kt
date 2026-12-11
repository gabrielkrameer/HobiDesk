package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Categoria
import com.br.hobi.portal.domain.entity.Chamado
import com.br.hobi.portal.domain.entity.ChamadoPausa
import com.br.hobi.portal.domain.entity.Prioridade
import com.br.hobi.portal.domain.entity.SequenciaChamado
import com.br.hobi.portal.domain.entity.Setor
import com.br.hobi.portal.domain.entity.Usuario
import com.br.hobi.portal.domain.enums.PerfilUsuario
import com.br.hobi.portal.domain.enums.StatusChamado
import com.br.hobi.portal.repository.ChamadoPausaRepository
import com.br.hobi.portal.repository.SequenciaChamadoRepository
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import java.time.Duration
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.Optional

@ExtendWith(MockKExtension::class)
class ChamadoSlaServiceTest {

    @MockK
    lateinit var sequenciaChamadoRepository: SequenciaChamadoRepository

    @MockK
    lateinit var chamadoPausaRepository: ChamadoPausaRepository

    @InjectMockKs
    lateinit var chamadoSlaService: ChamadoSlaService

    private val baseTime = OffsetDateTime.of(2027, 3, 10, 12, 0, 0, 0, ZoneOffset.UTC)

    private fun criarChamado(
        status: StatusChamado = StatusChamado.EM_ATENDIMENTO,
        horasPrimeiraResposta: Int = 2,
        horasSolucao: Int = 8
    ): Chamado {
        val setor = Setor(id = 1L, nome = "TI")
        val prioridade = Prioridade(
            id = 1L,
            nome = "Alta",
            ordem = 2,
            horasPrimeiraResposta = horasPrimeiraResposta,
            horasSolucao = horasSolucao
        )
        val categoria = Categoria(id = 1L, nome = "Rede", prioridadePadrao = prioridade)
        val solicitante = Usuario(
            id = 1L,
            nome = "Ana",
            email = "ana@hobiportal.com",
            senhaHash = "h",
            perfil = PerfilUsuario.SOLICITANTE,
            setor = setor
        )
        return Chamado(
            id = 100L,
            numero = "2027-00001",
            titulo = "Sem rede",
            descricao = "Queda total",
            status = status,
            categoria = categoria,
            prioridade = prioridade,
            solicitante = solicitante,
            registradoPor = solicitante,
            abertoEm = baseTime,
            prazoPrimeiraResposta = baseTime.plusHours(horasPrimeiraResposta.toLong()),
            prazoSolucao = baseTime.plusHours(horasSolucao.toLong())
        )
    }

    @Test
    fun `RN-002 gera número sequencial anual no formato AAAA-NNNNN e reinicia em novo ano`() {
        every { sequenciaChamadoRepository.findByAnoForUpdate(2027) } returns
            Optional.of(SequenciaChamado(ano = 2027, ultimoNumero = 41))
        every { sequenciaChamadoRepository.findByAnoForUpdate(2028) } returns Optional.empty()
        every { sequenciaChamadoRepository.save(any()) } answers { firstArg() }

        val numero2027 = chamadoSlaService.gerarProximoNumero(2027)
        val numero2028 = chamadoSlaService.gerarProximoNumero(2028)

        assertEquals("2027-00042", numero2027)
        assertEquals("2028-00001", numero2028)
    }

    @Test
    fun `RN-004 calcula prazos iniciais e recalcula a partir da abertura ao alterar prioridade`() {
        val prioridadeMedia = Prioridade(id = 2L, nome = "Média", ordem = 3, horasPrimeiraResposta = 4, horasSolucao = 24)
        val (prazoResp, prazoSol) = chamadoSlaService.calcularPrazosIniciais(baseTime, prioridadeMedia)
        assertEquals(baseTime.plusHours(4), prazoResp)
        assertEquals(baseTime.plusHours(24), prazoSol)

        val chamado = criarChamado(horasPrimeiraResposta = 4, horasSolucao = 24)
        val pausaEncerrada = ChamadoPausa(
            id = 1L,
            chamado = chamado,
            inicio = baseTime.plusHours(2),
            fim = baseTime.plusHours(5)
        )
        every { chamadoPausaRepository.findAllByChamadoIdOrderByInicioAsc(100L) } returns listOf(pausaEncerrada)

        val prioridadeCritica = Prioridade(id = 1L, nome = "Crítica", ordem = 1, horasPrimeiraResposta = 1, horasSolucao = 4)
        chamadoSlaService.recalcularPrazosPorPrioridade(chamado, prioridadeCritica)

        assertEquals(baseTime.plusHours(1), chamado.prazoPrimeiraResposta)
        assertEquals(baseTime.plusHours(7), chamado.prazoSolucao) // 4h SLA + 3h pausa encerrada
    }

    @Test
    fun `RN-009 encerrar pausa estende prazo de solução pelo tempo em espera`() {
        val chamado = criarChamado(status = StatusChamado.AGUARDANDO_SOLICITANTE, horasSolucao = 8)
        val pausaAberta = ChamadoPausa(id = 5L, chamado = chamado, inicio = baseTime.plusHours(1), fim = null)
        every { chamadoPausaRepository.findFirstByChamadoIdAndFimIsNullOrderByInicioDesc(100L) } returns Optional.of(pausaAberta)
        every { chamadoPausaRepository.save(any()) } answers { firstArg() }

        val duracao = chamadoSlaService.encerrarPausaSeAberta(chamado, baseTime.plusHours(3))

        assertEquals(Duration.ofHours(2), duracao)
        assertEquals(baseTime.plusHours(3), pausaAberta.fim)
        assertEquals(baseTime.plusHours(10), chamado.prazoSolucao)
    }

    @Test
    fun `RN-023 identifica chamado atrasado apenas quando passa do prazo e não está resolvido, fechado ou cancelado`() {
        val emAtendimento = criarChamado(status = StatusChamado.EM_ATENDIMENTO, horasSolucao = 8)
        val resolvido = criarChamado(status = StatusChamado.RESOLVIDO, horasSolucao = 8)
        val fechado = criarChamado(status = StatusChamado.FECHADO, horasSolucao = 8)
        val cancelado = criarChamado(status = StatusChamado.CANCELADO, horasSolucao = 8)

        val antesDoPrazo = baseTime.plusHours(7)
        val depoisDoPrazo = baseTime.plusHours(9)

        assertFalse(chamadoSlaService.estaAtrasado(emAtendimento, antesDoPrazo))
        assertTrue(chamadoSlaService.estaAtrasado(emAtendimento, depoisDoPrazo))
        assertFalse(chamadoSlaService.estaAtrasado(resolvido, depoisDoPrazo))
        assertFalse(chamadoSlaService.estaAtrasado(fechado, depoisDoPrazo))
        assertFalse(chamadoSlaService.estaAtrasado(cancelado, depoisDoPrazo))
    }

    @Test
    fun `RN-023 chamado pausado em Aguardando solicitante antes do vencimento não conta como atrasado durante a pausa`() {
        val pausado = criarChamado(status = StatusChamado.AGUARDANDO_SOLICITANTE, horasSolucao = 8)
        val pausaAberta = ChamadoPausa(id = 1L, chamado = pausado, inicio = baseTime.plusHours(3), fim = null)
        every { chamadoPausaRepository.findFirstByChamadoIdAndFimIsNullOrderByInicioDesc(100L) } returns Optional.of(pausaAberta)

        assertFalse(chamadoSlaService.estaAtrasado(pausado, baseTime.plusHours(12)))
    }

    @Test
    fun `RN-025 sinaliza SLA em risco quando restam 20 por cento ou menos do prazo de solução e chamado está ativo`() {
        val chamado = criarChamado(status = StatusChamado.EM_ATENDIMENTO, horasSolucao = 10)
        val pausado = criarChamado(status = StatusChamado.AGUARDANDO_SOLICITANTE, horasSolucao = 10)

        // Prazo total = 10h; 20% = 2h restantes -> a partir de +8h está em risco, em +7h não está, em +11h já atrasou
        assertFalse(chamadoSlaService.estaEmRiscoSla(chamado, baseTime.plusHours(7)))
        assertTrue(chamadoSlaService.estaEmRiscoSla(chamado, baseTime.plusHours(8)))
        assertTrue(chamadoSlaService.estaEmRiscoSla(chamado, baseTime.plusHours(9)))
        assertFalse(chamadoSlaService.estaEmRiscoSla(chamado, baseTime.plusHours(11)))
        assertFalse(chamadoSlaService.estaEmRiscoSla(pausado, baseTime.plusHours(9)))
    }
}

package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Categoria
import com.br.hobi.portal.domain.entity.Chamado
import com.br.hobi.portal.domain.entity.ChamadoPausa
import com.br.hobi.portal.domain.entity.Prioridade
import com.br.hobi.portal.domain.entity.Setor
import com.br.hobi.portal.domain.entity.Usuario
import com.br.hobi.portal.domain.enums.PerfilUsuario
import com.br.hobi.portal.domain.enums.StatusChamado
import com.br.hobi.portal.repository.ChamadoPausaRepository
import com.br.hobi.portal.repository.ChamadoRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.data.jpa.domain.Specification
import java.time.Clock
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

class IndicadoresServiceTest {

    private lateinit var chamadoRepository: ChamadoRepository
    private lateinit var chamadoPausaRepository: ChamadoPausaRepository
    private lateinit var chamadoSlaService: ChamadoSlaService
    private lateinit var service: IndicadoresService

    private val agoraInstant = Instant.parse("2027-03-15T18:00:00Z")
    private val agoraUtc = OffsetDateTime.ofInstant(agoraInstant, ZoneOffset.UTC)
    private val clock = Clock.fixed(agoraInstant, ZoneOffset.UTC)

    private val setor = Setor(id = 1L, nome = "TI")
    private val prioridadeAlta = Prioridade(id = 1L, nome = "Alta", ordem = 2, horasPrimeiraResposta = 2, horasSolucao = 8)
    private val catRede = Categoria(id = 1L, nome = "Rede", prioridadePadrao = prioridadeAlta)
    private val catHardware = Categoria(id = 2L, nome = "Hardware", prioridadePadrao = prioridadeAlta)
    private val solicitante = Usuario(id = 1L, nome = "Ana", email = "ana@hobi.com", senhaHash = "h", perfil = PerfilUsuario.SOLICITANTE, setor = setor)
    private val tecnico1 = Usuario(id = 2L, nome = "Carlos", email = "carlos@hobi.com", senhaHash = "h", perfil = PerfilUsuario.TECNICO, setor = setor)
    private val tecnico2 = Usuario(id = 3L, nome = "Daniela", email = "daniela@hobi.com", senhaHash = "h", perfil = PerfilUsuario.TECNICO, setor = setor)

    @BeforeEach
    fun setup() {
        chamadoRepository = mockk()
        chamadoPausaRepository = mockk()
        chamadoSlaService = mockk()
        service = IndicadoresService(chamadoRepository, chamadoPausaRepository, chamadoSlaService, clock)
    }

    @Test
    fun `RF-30 a RF-33 calcula totais, percentual SLA, atrasados, tempos descontando pausas e média de avaliações`() {
        val base = agoraUtc.minusHours(12)

        // Chamado 1: FECHADO dentro do SLA (aberto em base, 1a resp +1h, pausou 2h, resolvido em +6h -> líquido 4h), nota 5
        val c1 = Chamado(
            id = 1L,
            numero = "2027-00001",
            titulo = "Rede 1",
            descricao = "D1",
            status = StatusChamado.FECHADO,
            categoria = catRede,
            prioridade = prioridadeAlta,
            solicitante = solicitante,
            registradoPor = solicitante,
            responsavel = tecnico1,
            abertoEm = base,
            prazoPrimeiraResposta = base.plusHours(2),
            prazoSolucao = base.plusHours(10), // 8h + 2h pausa
            primeiraRespostaEm = base.plusHours(1),
            resolvidoEm = base.plusHours(6),
            fechadoEm = base.plusHours(7),
            avaliacaoNota = 5
        )
        val pausaC1 = ChamadoPausa(id = 10L, chamado = c1, inicio = base.plusHours(2), fim = base.plusHours(4))

        // Chamado 2: RESOLVIDO fora do SLA (aberto em base, 1a resp +3h, resolvido em +10h > prazo +8h), nota 3
        val c2 = Chamado(
            id = 2L,
            numero = "2027-00002",
            titulo = "Rede 2",
            descricao = "D2",
            status = StatusChamado.RESOLVIDO,
            categoria = catRede,
            prioridade = prioridadeAlta,
            solicitante = solicitante,
            registradoPor = solicitante,
            responsavel = tecnico1,
            abertoEm = base,
            prazoPrimeiraResposta = base.plusHours(2),
            prazoSolucao = base.plusHours(8),
            primeiraRespostaEm = base.plusHours(3),
            resolvidoEm = base.plusHours(10),
            avaliacaoNota = 3
        )

        // Chamado 3: EM_ATENDIMENTO atrasado (prazoSolucao já passou)
        val c3 = Chamado(
            id = 3L,
            numero = "2027-00003",
            titulo = "Monitor",
            descricao = "D3",
            status = StatusChamado.EM_ATENDIMENTO,
            categoria = catHardware,
            prioridade = prioridadeAlta,
            solicitante = solicitante,
            registradoPor = solicitante,
            responsavel = tecnico2,
            abertoEm = base,
            prazoPrimeiraResposta = base.plusHours(2),
            prazoSolucao = base.plusHours(8),
            primeiraRespostaEm = base.plusHours(2)
        )

        every { chamadoRepository.findAll(any<Specification<Chamado>>()) } returns listOf(c1, c2, c3)
        every { chamadoPausaRepository.findAllByChamadoIdIn(listOf(1L, 2L, 3L)) } returns listOf(pausaC1)
        every { chamadoSlaService.estaAtrasado(c1, agoraUtc) } returns false
        every { chamadoSlaService.estaAtrasado(c2, agoraUtc) } returns false
        every { chamadoSlaService.estaAtrasado(c3, agoraUtc) } returns true

        val painel = service.obterPainel(null, null)

        // RF-30
        assertEquals(3L, painel.totais.totalChamados)
        assertEquals(2L, painel.totais.porCategoria.first { it.categoriaNome == "Rede" }.total)
        assertEquals(1L, painel.totais.porCategoria.first { it.categoriaNome == "Hardware" }.total)
        assertEquals(1L, painel.totais.porStatus.first { it.status == StatusChamado.EM_ATENDIMENTO }.total)

        // RF-31
        assertEquals(2L, painel.sla.totalResolvidos)
        assertEquals(1L, painel.sla.resolvidosDentroSla)
        assertEquals(50.0, painel.sla.percentualDentroSla)
        assertEquals(1L, painel.sla.totalAtrasados)
        assertEquals("2027-00003", painel.sla.atrasados.first().numero)

        // RF-32 (Carlos: 1a resp média (1+3)/2 = 2.0h; solução líquida média (4+10)/2 = 7.0h)
        val tempoCarlos = painel.temposPorTecnico.first { it.tecnicoNome == "Carlos" }
        assertEquals(2.0, tempoCarlos.tempoMedioPrimeiraRespostaHoras)
        assertEquals(7.0, tempoCarlos.tempoMedioSolucaoHoras)

        // RF-33 (Carlos: (5+3)/2 = 4.0)
        assertEquals(1, painel.avaliacoesPorTecnico.size)
        assertEquals("Carlos", painel.avaliacoesPorTecnico.first().tecnicoNome)
        assertEquals(4.0, painel.avaliacoesPorTecnico.first().mediaNota)
        assertEquals(2L, painel.avaliacoesPorTecnico.first().totalAvaliacoes)
    }

    @Test
    fun `EXTRA exportarCsv gera CSV com BOM UTF-8, escape RFC-4180 e datas em America Sao Paulo`() {
        val abertoUtc = OffsetDateTime.parse("2027-03-15T15:00:00Z") // 12:00:00 em America/Sao_Paulo (-03:00)

        val dentroSla = Chamado(
            id = 1L,
            numero = "2027-00010",
            titulo = "Erro no Wi-Fi, sala \"A\"",
            descricao = "D1",
            status = StatusChamado.FECHADO,
            categoria = catRede,
            prioridade = prioridadeAlta,
            solicitante = solicitante,
            registradoPor = solicitante,
            responsavel = tecnico1,
            abertoEm = abertoUtc,
            prazoPrimeiraResposta = abertoUtc.plusHours(2),
            prazoSolucao = abertoUtc.plusHours(8),
            primeiraRespostaEm = abertoUtc.plusHours(1),
            resolvidoEm = abertoUtc.plusHours(2),
            fechadoEm = abertoUtc.plusHours(3),
            avaliacaoNota = 5
        )
        val emAtraso = Chamado(
            id = 2L,
            numero = "2027-00011",
            titulo = "Monitor sem sinal",
            descricao = "D2",
            status = StatusChamado.EM_ATENDIMENTO,
            categoria = catHardware,
            prioridade = prioridadeAlta,
            solicitante = solicitante,
            registradoPor = solicitante,
            responsavel = tecnico2,
            abertoEm = abertoUtc.minusHours(10),
            prazoPrimeiraResposta = abertoUtc.minusHours(8),
            prazoSolucao = abertoUtc.minusHours(2)
        )

        every { chamadoRepository.findAll(any<Specification<Chamado>>()) } returns listOf(emAtraso, dentroSla)
        every { chamadoSlaService.estaAtrasado(dentroSla, agoraUtc) } returns false
        every { chamadoSlaService.estaAtrasado(emAtraso, agoraUtc) } returns true

        val csvBytes = service.exportarCsv(null, null)
        val csv = csvBytes.toString(Charsets.UTF_8)

        org.junit.jupiter.api.Assertions.assertTrue(csv.startsWith("\uFEFFnumero,titulo,status,categoria,prioridade,solicitante,responsavel,aberto_em,prazo_solucao,primeira_resposta_em,resolvido_em,fechado_em,dentro_sla,atrasado,avaliacao_nota"))
        val linhas = csv.removePrefix("\uFEFF").trimEnd().lines()
        assertEquals(3, linhas.size)
        // Ordenado por abertoEm desc: dentroSla primeiro
        assertEquals(
            "2027-00010,\"Erro no Wi-Fi, sala \"\"A\"\"\",FECHADO,Rede,Alta,Ana,Carlos,2027-03-15 12:00:00,2027-03-15 20:00:00,2027-03-15 13:00:00,2027-03-15 14:00:00,2027-03-15 15:00:00,SIM,NAO,5",
            linhas[1]
        )
        assertEquals(
            "2027-00011,Monitor sem sinal,EM_ATENDIMENTO,Hardware,Alta,Ana,Daniela,2027-03-15 02:00:00,2027-03-15 10:00:00,,,, ,SIM,".replace(", ,", ",,"),
            linhas[2]
        )
    }
}

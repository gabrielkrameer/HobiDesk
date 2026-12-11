package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Categoria
import com.br.hobi.portal.domain.entity.Chamado
import com.br.hobi.portal.domain.entity.ChamadoComentario
import com.br.hobi.portal.domain.entity.ChamadoHistorico
import com.br.hobi.portal.domain.entity.ChamadoPausa
import com.br.hobi.portal.domain.entity.Prioridade
import com.br.hobi.portal.domain.entity.Setor
import com.br.hobi.portal.domain.entity.Usuario
import com.br.hobi.portal.domain.enums.CampoHistorico
import com.br.hobi.portal.domain.enums.PerfilUsuario
import com.br.hobi.portal.domain.enums.StatusChamado
import com.br.hobi.portal.dto.chamado.AbrirChamadoRequest
import com.br.hobi.portal.dto.chamado.AlterarPrioridadeRequest
import com.br.hobi.portal.dto.chamado.CancelarChamadoRequest
import com.br.hobi.portal.dto.chamado.PedirInformacaoRequest
import com.br.hobi.portal.dto.chamado.ReabrirChamadoRequest
import com.br.hobi.portal.dto.chamado.ResolverChamadoRequest
import com.br.hobi.portal.dto.chamado.TransferirChamadoRequest
import com.br.hobi.portal.exception.BusinessRuleException
import com.br.hobi.portal.exception.ResourceNotFoundException
import com.br.hobi.portal.repository.CategoriaRepository
import com.br.hobi.portal.repository.ChamadoAnexoRepository
import com.br.hobi.portal.repository.ChamadoComentarioRepository
import com.br.hobi.portal.repository.ChamadoHistoricoRepository
import com.br.hobi.portal.repository.ChamadoRepository
import com.br.hobi.portal.repository.PrioridadeRepository
import com.br.hobi.portal.repository.UsuarioRepository
import com.br.hobi.portal.security.UsuarioPrincipal
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.Optional

class ChamadoServiceTest {

    private lateinit var chamadoRepository: ChamadoRepository
    private lateinit var categoriaRepository: CategoriaRepository
    private lateinit var prioridadeRepository: PrioridadeRepository
    private lateinit var usuarioRepository: UsuarioRepository
    private lateinit var chamadoComentarioRepository: ChamadoComentarioRepository
    private lateinit var chamadoAnexoRepository: ChamadoAnexoRepository
    private lateinit var chamadoHistoricoRepository: ChamadoHistoricoRepository
    private lateinit var chamadoSlaService: ChamadoSlaService
    private lateinit var chamadoService: ChamadoService

    private val agoraInstant = Instant.parse("2027-03-10T15:00:00Z")
    private val agoraUtc = OffsetDateTime.ofInstant(agoraInstant, ZoneOffset.UTC)
    private val clock: Clock = Clock.fixed(agoraInstant, ZoneOffset.UTC)

    private val setorTi = Setor(id = 1L, nome = "TI")
    private val prioridadeAlta = Prioridade(id = 2L, nome = "Alta", ordem = 2, horasPrimeiraResposta = 2, horasSolucao = 8)
    private val prioridadeCritica = Prioridade(id = 1L, nome = "Crítica", ordem = 1, horasPrimeiraResposta = 1, horasSolucao = 4)
    private val categoriaRede = Categoria(id = 10L, nome = "Rede", prioridadePadrao = prioridadeAlta, ativo = true)
    private val categoriaInativa = Categoria(id = 11L, nome = "Fax", prioridadePadrao = prioridadeAlta, ativo = false)

    private val solicitante = Usuario(id = 1L, nome = "Ana", email = "ana@hobi.com", senhaHash = "h", perfil = PerfilUsuario.SOLICITANTE, setor = setorTi)
    private val outroSolicitante = Usuario(id = 2L, nome = "Bruno", email = "bruno@hobi.com", senhaHash = "h", perfil = PerfilUsuario.SOLICITANTE, setor = setorTi)
    private val tecnico1 = Usuario(id = 3L, nome = "Carlos", email = "carlos@hobi.com", senhaHash = "h", perfil = PerfilUsuario.TECNICO, setor = setorTi)
    private val tecnico2 = Usuario(id = 4L, nome = "Daniela", email = "daniela@hobi.com", senhaHash = "h", perfil = PerfilUsuario.TECNICO, setor = setorTi)
    private val tecnicoInativo = Usuario(id = 5L, nome = "Eduardo", email = "edu@hobi.com", senhaHash = "h", perfil = PerfilUsuario.TECNICO, setor = setorTi, ativo = false)
    private val admin = Usuario(id = 6L, nome = "Admin", email = "admin@hobi.com", senhaHash = "h", perfil = PerfilUsuario.ADMIN, setor = setorTi)

    private val principalSolicitante = UsuarioPrincipal.from(solicitante)
    private val principalOutroSolicitante = UsuarioPrincipal.from(outroSolicitante)
    private val principalTecnico1 = UsuarioPrincipal.from(tecnico1)
    private val principalTecnico2 = UsuarioPrincipal.from(tecnico2)
    private val principalAdmin = UsuarioPrincipal.from(admin)

    @BeforeEach
    fun setup() {
        chamadoRepository = mockk()
        categoriaRepository = mockk()
        prioridadeRepository = mockk()
        usuarioRepository = mockk()
        chamadoComentarioRepository = mockk()
        chamadoAnexoRepository = mockk()
        chamadoHistoricoRepository = mockk()
        chamadoSlaService = mockk()

        chamadoService = ChamadoService(
            chamadoRepository = chamadoRepository,
            categoriaRepository = categoriaRepository,
            prioridadeRepository = prioridadeRepository,
            usuarioRepository = usuarioRepository,
            chamadoComentarioRepository = chamadoComentarioRepository,
            chamadoAnexoRepository = chamadoAnexoRepository,
            chamadoHistoricoRepository = chamadoHistoricoRepository,
            chamadoSlaService = chamadoSlaService,
            clock = clock
        )

        every { chamadoComentarioRepository.findAllByChamadoIdOrderByCriadoEmAsc(any()) } returns emptyList()
        every { chamadoComentarioRepository.findAllByChamadoIdAndInternoFalseOrderByCriadoEmAsc(any()) } returns emptyList()
        every { chamadoAnexoRepository.findAllByChamadoIdOrderByCriadoEmAsc(any()) } returns emptyList()
        every { chamadoHistoricoRepository.findAllByChamadoIdOrderByCriadoEmAsc(any()) } returns emptyList()
        every { chamadoSlaService.estaAtrasado(any(), any()) } returns false
        every { chamadoSlaService.estaEmRiscoSla(any(), any()) } returns false
    }

    private fun criarChamado(
        status: StatusChamado = StatusChamado.ABERTO,
        responsavel: Usuario? = null
    ): Chamado = Chamado(
        id = 50L,
        numero = "2027-00001",
        titulo = "Sem internet",
        descricao = "Cabo desconectado",
        status = status,
        categoria = categoriaRede,
        prioridade = prioridadeAlta,
        solicitante = solicitante,
        registradoPor = solicitante,
        responsavel = responsavel,
        abertoEm = agoraUtc.minusHours(1),
        prazoPrimeiraResposta = agoraUtc.plusHours(1),
        prazoSolucao = agoraUtc.plusHours(7)
    )

    @Test
    fun `RN-001 solicitante não pode abrir chamado para outro colaborador`() {
        every { usuarioRepository.findById(1L) } returns Optional.of(solicitante)

        val ex = assertThrows(BusinessRuleException::class.java) {
            chamadoService.abrir(
                AbrirChamadoRequest(titulo = "Teste", descricao = "Desc", categoriaId = 10L, solicitanteId = 2L),
                principalSolicitante
            )
        }

        assertEquals("RN-001", ex.codigo)
    }

    @Test
    fun `RN-001 técnico pode abrir chamado em nome de colaborador registrando solicitante e quem registrou`() {
        every { usuarioRepository.findById(3L) } returns Optional.of(tecnico1)
        every { usuarioRepository.findById(1L) } returns Optional.of(solicitante)
        every { categoriaRepository.findById(10L) } returns Optional.of(categoriaRede)
        every { chamadoSlaService.gerarProximoNumero(2027) } returns "2027-00001"
        every { chamadoSlaService.calcularPrazosIniciais(agoraUtc, prioridadeAlta) } returns
            (agoraUtc.plusHours(2) to agoraUtc.plusHours(8))
        every { chamadoRepository.save(any()) } answers {
            val c = firstArg<Chamado>()
            Chamado(
                id = 50L,
                numero = c.numero,
                titulo = c.titulo,
                descricao = c.descricao,
                status = c.status,
                categoria = c.categoria,
                prioridade = c.prioridade,
                solicitante = c.solicitante,
                registradoPor = c.registradoPor,
                abertoEm = c.abertoEm,
                prazoPrimeiraResposta = c.prazoPrimeiraResposta,
                prazoSolucao = c.prazoSolucao
            )
        }

        val detalhe = chamadoService.abrir(
            AbrirChamadoRequest(titulo = "Telefone fora", descricao = "Sem sinal", categoriaId = 10L, solicitanteId = 1L),
            principalTecnico1
        )

        assertEquals("2027-00001", detalhe.numero)
        assertEquals(1L, detalhe.solicitanteId)
        assertEquals(3L, detalhe.registradoPorId)
        assertEquals(prioridadeAlta.id, detalhe.prioridadeId)
    }

    @Test
    fun `RN-022 não permite abrir chamado em categoria inativa`() {
        every { usuarioRepository.findById(1L) } returns Optional.of(solicitante)
        every { categoriaRepository.findById(11L) } returns Optional.of(categoriaInativa)

        val ex = assertThrows(BusinessRuleException::class.java) {
            chamadoService.abrir(
                AbrirChamadoRequest(titulo = "Fax quebrado", descricao = "Não imprime", categoriaId = 11L),
                principalSolicitante
            )
        }

        assertEquals("RN-022", ex.codigo)
    }

    @Test
    fun `RN-006 ao assumir chamado técnico vira responsável, status passa para Em atendimento e grava primeira resposta`() {
        val chamado = criarChamado(status = StatusChamado.ABERTO, responsavel = null)
        every { chamadoRepository.findById(50L) } returns Optional.of(chamado)
        every { usuarioRepository.findById(3L) } returns Optional.of(tecnico1)
        every { chamadoRepository.save(chamado) } returns chamado
        val historicos = mutableListOf<ChamadoHistorico>()
        every { chamadoHistoricoRepository.save(capture(historicos)) } answers { firstArg() }

        val detalhe = chamadoService.assumir(50L, principalTecnico1)

        assertEquals(StatusChamado.EM_ATENDIMENTO, detalhe.status)
        assertEquals(3L, detalhe.responsavelId)
        assertEquals(agoraUtc, detalhe.primeiraRespostaEm)
        assertEquals(listOf(CampoHistorico.RESPONSAVEL, CampoHistorico.STATUS), historicos.map { it.campo })
    }

    @Test
    fun `RN-005 rejeita transição inválida ao tentar resolver chamado em status Aberto`() {
        val chamado = criarChamado(status = StatusChamado.ABERTO, responsavel = null)
        every { chamadoRepository.findById(50L) } returns Optional.of(chamado)

        val ex = assertThrows(BusinessRuleException::class.java) {
            chamadoService.resolver(50L, ResolverChamadoRequest("Resolvido"), principalAdmin)
        }

        assertEquals("RN-005", ex.codigo)
    }

    @Test
    fun `RN-007 técnico que não é o responsável não pode alterar o chamado`() {
        val chamado = criarChamado(status = StatusChamado.EM_ATENDIMENTO, responsavel = tecnico1)
        every { chamadoRepository.findById(50L) } returns Optional.of(chamado)

        val ex = assertThrows(BusinessRuleException::class.java) {
            chamadoService.resolver(50L, ResolverChamadoRequest("Tentei resolver"), principalTecnico2)
        }

        assertEquals("RN-007", ex.codigo)
    }

    @Test
    fun `RN-008 transferência exige técnico ativo diferente do atual e grava motivo no histórico e comentário`() {
        val chamado = criarChamado(status = StatusChamado.EM_ATENDIMENTO, responsavel = tecnico1)
        every { chamadoRepository.findById(50L) } returns Optional.of(chamado)
        every { usuarioRepository.findById(5L) } returns Optional.of(tecnicoInativo)

        val exInativo = assertThrows(BusinessRuleException::class.java) {
            chamadoService.transferir(50L, TransferirChamadoRequest(5L, "Férias"), principalTecnico1)
        }
        assertEquals("RN-008", exInativo.codigo)

        every { usuarioRepository.findById(3L) } returns Optional.of(tecnico1)
        val exMesmo = assertThrows(BusinessRuleException::class.java) {
            chamadoService.transferir(50L, TransferirChamadoRequest(3L, "Mesmo"), principalTecnico1)
        }
        assertEquals("RN-008", exMesmo.codigo)

        every { usuarioRepository.findById(4L) } returns Optional.of(tecnico2)
        every { chamadoRepository.save(chamado) } returns chamado
        every { chamadoComentarioRepository.save(any()) } answers { firstArg() }
        val histSlot = slot<ChamadoHistorico>()
        every { chamadoHistoricoRepository.save(capture(histSlot)) } answers { firstArg() }

        val detalhe = chamadoService.transferir(50L, TransferirChamadoRequest(4L, "Especialista em rede"), principalTecnico1)

        assertEquals(4L, detalhe.responsavelId)
        assertEquals(CampoHistorico.RESPONSAVEL, histSlot.captured.campo)
        assertEquals("Carlos", histSlot.captured.valorAnterior)
        assertEquals("Daniela", histSlot.captured.valorNovo)
        assertEquals("Especialista em rede", histSlot.captured.observacao)
    }

    @Test
    fun `RN-003 e RN-020 alterar prioridade recalcula prazos e registra histórico com justificativa`() {
        val chamado = criarChamado(status = StatusChamado.EM_ATENDIMENTO, responsavel = tecnico1)
        every { chamadoRepository.findById(50L) } returns Optional.of(chamado)
        every { prioridadeRepository.findById(1L) } returns Optional.of(prioridadeCritica)
        every { usuarioRepository.findById(3L) } returns Optional.of(tecnico1)
        every { chamadoSlaService.recalcularPrazosPorPrioridade(chamado, prioridadeCritica) } returns Unit
        every { chamadoRepository.save(chamado) } returns chamado
        val histSlot = slot<ChamadoHistorico>()
        every { chamadoHistoricoRepository.save(capture(histSlot)) } answers { firstArg() }

        val detalhe = chamadoService.alterarPrioridade(
            50L,
            AlterarPrioridadeRequest(1L, "Impactando todo o setor"),
            principalTecnico1
        )

        assertEquals(1L, detalhe.prioridadeId)
        verify(exactly = 1) { chamadoSlaService.recalcularPrazosPorPrioridade(chamado, prioridadeCritica) }
        assertEquals(CampoHistorico.PRIORIDADE, histSlot.captured.campo)
        assertEquals("Alta", histSlot.captured.valorAnterior)
        assertEquals("Crítica", histSlot.captured.valorNovo)
        assertEquals("Impactando todo o setor", histSlot.captured.observacao)
    }

    @Test
    fun `RN-009 pedir informação grava comentário público, abre pausa e muda status para Aguardando solicitante`() {
        val chamado = criarChamado(status = StatusChamado.EM_ATENDIMENTO, responsavel = tecnico1)
        every { chamadoRepository.findById(50L) } returns Optional.of(chamado)
        every { usuarioRepository.findById(3L) } returns Optional.of(tecnico1)
        every { chamadoRepository.save(chamado) } returns chamado
        val comentarioSlot = slot<ChamadoComentario>()
        every { chamadoComentarioRepository.save(capture(comentarioSlot)) } answers { firstArg() }
        every { chamadoSlaService.iniciarPausa(chamado, agoraUtc) } returns ChamadoPausa(id = 1L, chamado = chamado, inicio = agoraUtc)
        every { chamadoHistoricoRepository.save(any()) } answers { firstArg() }

        val detalhe = chamadoService.pedirInformacao(50L, PedirInformacaoRequest("Qual o patrimônio da máquina?"), principalTecnico1)

        assertEquals(StatusChamado.AGUARDANDO_SOLICITANTE, detalhe.status)
        assertEquals(false, comentarioSlot.captured.interno)
        assertEquals("Qual o patrimônio da máquina?", comentarioSlot.captured.texto)
        verify(exactly = 1) { chamadoSlaService.iniciarPausa(chamado, agoraUtc) }
    }

    @Test
    fun `RN-011 resolver chamado exige descrição da solução e grava data de resolução`() {
        val chamado = criarChamado(status = StatusChamado.EM_ATENDIMENTO, responsavel = tecnico1)
        every { chamadoRepository.findById(50L) } returns Optional.of(chamado)
        every { usuarioRepository.findById(3L) } returns Optional.of(tecnico1)
        every { chamadoRepository.save(chamado) } returns chamado
        every { chamadoHistoricoRepository.save(any()) } answers { firstArg() }

        val detalhe = chamadoService.resolver(50L, ResolverChamadoRequest("Cabo substituído e testado."), principalTecnico1)

        assertEquals(StatusChamado.RESOLVIDO, detalhe.status)
        assertEquals("Cabo substituído e testado.", detalhe.solucao)
        assertEquals(agoraUtc, detalhe.resolvidoEm)
    }

    @Test
    fun `RN-012 solicitante confirma solução e fecha o chamado`() {
        val chamado = criarChamado(status = StatusChamado.RESOLVIDO, responsavel = tecnico1)
        every { chamadoRepository.findById(50L) } returns Optional.of(chamado)
        every { usuarioRepository.findById(1L) } returns Optional.of(solicitante)
        every { chamadoRepository.save(chamado) } returns chamado
        every { chamadoHistoricoRepository.save(any()) } answers { firstArg() }

        val detalhe = chamadoService.confirmarSolucao(50L, principalSolicitante)

        assertEquals(StatusChamado.FECHADO, detalhe.status)
        assertEquals(agoraUtc, detalhe.fechadoEm)
    }

    @Test
    fun `RN-013 reabrir exige motivo e devolve chamado ao mesmo responsável em Em atendimento`() {
        val chamado = criarChamado(status = StatusChamado.RESOLVIDO, responsavel = tecnico1).apply {
            resolvidoEm = agoraUtc.minusHours(2)
        }
        every { chamadoRepository.findById(50L) } returns Optional.of(chamado)
        every { usuarioRepository.findById(1L) } returns Optional.of(solicitante)
        every { chamadoRepository.save(chamado) } returns chamado
        every { chamadoComentarioRepository.save(any()) } answers { firstArg() }
        every { chamadoHistoricoRepository.save(any()) } answers { firstArg() }

        val detalhe = chamadoService.reabrir(50L, ReabrirChamadoRequest("Voltou a cair"), principalSolicitante)

        assertEquals(StatusChamado.EM_ATENDIMENTO, detalhe.status)
        assertEquals(3L, detalhe.responsavelId)
        assertNull(detalhe.resolvidoEm)
    }

    @Test
    fun `RN-014 só cancela chamado em status Aberto`() {
        val chamadoEmAtendimento = criarChamado(status = StatusChamado.EM_ATENDIMENTO, responsavel = tecnico1)
        every { chamadoRepository.findById(50L) } returns Optional.of(chamadoEmAtendimento)

        val ex = assertThrows(BusinessRuleException::class.java) {
            chamadoService.cancelar(50L, CancelarChamadoRequest("Desisti"), principalSolicitante)
        }
        assertEquals("RN-014", ex.codigo)

        val chamadoAberto = criarChamado(status = StatusChamado.ABERTO, responsavel = null)
        every { chamadoRepository.findById(50L) } returns Optional.of(chamadoAberto)
        every { usuarioRepository.findById(1L) } returns Optional.of(solicitante)
        every { chamadoRepository.save(chamadoAberto) } returns chamadoAberto
        every { chamadoHistoricoRepository.save(any()) } answers { firstArg() }

        val cancelado = chamadoService.cancelar(50L, CancelarChamadoRequest("Problema resolvido sozinho"), principalSolicitante)
        assertEquals(StatusChamado.CANCELADO, cancelado.status)
        assertEquals("Problema resolvido sozinho", cancelado.motivoCancelamento)
        assertNotNull(cancelado.canceladoEm)
    }

    @Test
    fun `RN-016 detalhe do chamado nunca devolve comentários internos ao solicitante`() {
        val chamado = criarChamado(status = StatusChamado.EM_ATENDIMENTO, responsavel = tecnico1)
        val comentarioPublico = ChamadoComentario(id = 1L, chamado = chamado, autor = tecnico1, texto = "Público", interno = false, criadoEm = agoraUtc)
        every { chamadoRepository.findById(50L) } returns Optional.of(chamado)
        every { chamadoComentarioRepository.findAllByChamadoIdAndInternoFalseOrderByCriadoEmAsc(50L) } returns listOf(comentarioPublico)

        val detalhe = chamadoService.buscarDetalhe(50L, principalSolicitante)

        assertEquals(1, detalhe.comentarios.size)
        assertEquals("Público", detalhe.comentarios.first().texto)
        verify(exactly = 1) { chamadoComentarioRepository.findAllByChamadoIdAndInternoFalseOrderByCriadoEmAsc(50L) }
        verify(exactly = 0) { chamadoComentarioRepository.findAllByChamadoIdOrderByCriadoEmAsc(50L) }
    }

    @Test
    fun `RN-017 solicitante buscando chamado de outra pessoa recebe 404`() {
        val chamado = criarChamado(status = StatusChamado.ABERTO)
        every { chamadoRepository.findById(50L) } returns Optional.of(chamado)

        assertThrows(ResourceNotFoundException::class.java) {
            chamadoService.buscarDetalhe(50L, principalOutroSolicitante)
        }
    }

    @Test
    fun `RN-019 chamado Fechado ou Cancelado não aceita alterações`() {
        val fechado = criarChamado(status = StatusChamado.FECHADO, responsavel = tecnico1)
        every { chamadoRepository.findById(50L) } returns Optional.of(fechado)

        val ex = assertThrows(BusinessRuleException::class.java) {
            chamadoService.alterarPrioridade(50L, AlterarPrioridadeRequest(1L, "Teste"), principalAdmin)
        }

        assertEquals("RN-019", ex.codigo)
    }

    @Test
    fun `RN-020 toda mudança de status, prioridade ou responsável grava histórico com valor anterior, novo, usuário e data`() {
        val chamado = criarChamado(status = StatusChamado.EM_ATENDIMENTO, responsavel = tecnico1)
        every { chamadoRepository.findById(50L) } returns Optional.of(chamado)
        every { usuarioRepository.findById(3L) } returns Optional.of(tecnico1)
        every { chamadoRepository.save(chamado) } returns chamado
        val histSlot = slot<ChamadoHistorico>()
        every { chamadoHistoricoRepository.save(capture(histSlot)) } answers { firstArg() }

        chamadoService.resolver(50L, ResolverChamadoRequest("Substituição concluída"), principalTecnico1)

        assertEquals(CampoHistorico.STATUS, histSlot.captured.campo)
        assertEquals("EM_ATENDIMENTO", histSlot.captured.valorAnterior)
        assertEquals("RESOLVIDO", histSlot.captured.valorNovo)
        assertEquals(tecnico1.id, histSlot.captured.usuario?.id)
        assertEquals(agoraUtc, histSlot.captured.criadoEm)
    }
}

package com.br.hobi.portal.service

import com.br.hobi.portal.config.StorageProperties
import com.br.hobi.portal.domain.entity.Categoria
import com.br.hobi.portal.domain.entity.Chamado
import com.br.hobi.portal.domain.entity.ChamadoAnexo
import com.br.hobi.portal.domain.entity.Prioridade
import com.br.hobi.portal.domain.entity.Setor
import com.br.hobi.portal.domain.entity.Usuario
import com.br.hobi.portal.domain.enums.PerfilUsuario
import com.br.hobi.portal.domain.enums.StatusChamado
import com.br.hobi.portal.exception.BusinessRuleException
import com.br.hobi.portal.repository.ChamadoAnexoRepository
import com.br.hobi.portal.repository.ChamadoRepository
import com.br.hobi.portal.repository.UsuarioRepository
import com.br.hobi.portal.security.UsuarioPrincipal
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.springframework.mock.web.MockMultipartFile
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.Optional

class ChamadoAnexoServiceTest {

    @TempDir
    lateinit var tempDir: Path

    private lateinit var chamadoRepository: ChamadoRepository
    private lateinit var chamadoAnexoRepository: ChamadoAnexoRepository
    private lateinit var usuarioRepository: UsuarioRepository
    private lateinit var service: ChamadoAnexoService

    private val agoraInstant = Instant.parse("2027-03-10T18:00:00Z")
    private val agoraUtc = OffsetDateTime.ofInstant(agoraInstant, ZoneOffset.UTC)
    private val clock = Clock.fixed(agoraInstant, ZoneOffset.UTC)

    private val setor = Setor(id = 1L, nome = "TI")
    private val prioridade = Prioridade(id = 1L, nome = "Alta", ordem = 2, horasPrimeiraResposta = 2, horasSolucao = 8)
    private val categoria = Categoria(id = 1L, nome = "Hardware", prioridadePadrao = prioridade)
    private val solicitante = Usuario(id = 1L, nome = "Ana", email = "ana@hobi.com", senhaHash = "h", perfil = PerfilUsuario.SOLICITANTE, setor = setor)
    private val principalSolicitante = UsuarioPrincipal.from(solicitante)

    @BeforeEach
    fun setup() {
        chamadoRepository = mockk()
        chamadoAnexoRepository = mockk()
        usuarioRepository = mockk()

        service = ChamadoAnexoService(
            chamadoRepository = chamadoRepository,
            chamadoAnexoRepository = chamadoAnexoRepository,
            usuarioRepository = usuarioRepository,
            storageProperties = StorageProperties(anexosDir = tempDir.toString()),
            clock = clock
        )
    }

    private fun criarChamado(status: StatusChamado = StatusChamado.ABERTO): Chamado = Chamado(
        id = 20L,
        numero = "2027-00020",
        titulo = "Monitor piscando",
        descricao = "Tela falha",
        status = status,
        categoria = categoria,
        prioridade = prioridade,
        solicitante = solicitante,
        registradoPor = solicitante,
        abertoEm = agoraUtc.minusHours(1),
        prazoPrimeiraResposta = agoraUtc.plusHours(1),
        prazoSolucao = agoraUtc.plusHours(7)
    )

    @Test
    fun `RN-018 grava anexo válido em pasta local e persiste metadados`() {
        val chamado = criarChamado()
        val arquivo = MockMultipartFile("arquivo", "foto.png", "image/png", ByteArray(1024) { 1 })
        every { chamadoRepository.findById(20L) } returns Optional.of(chamado)
        every { chamadoAnexoRepository.countByChamadoId(20L) } returns 0L
        every { usuarioRepository.findById(1L) } returns Optional.of(solicitante)
        var caminhoSalvo = ""
        every { chamadoAnexoRepository.save(any()) } answers {
            val a = firstArg<ChamadoAnexo>()
            caminhoSalvo = a.caminho
            ChamadoAnexo(
                id = 1L,
                chamado = a.chamado,
                enviadoPor = a.enviadoPor,
                nomeOriginal = a.nomeOriginal,
                tipoConteudo = a.tipoConteudo,
                tamanhoBytes = a.tamanhoBytes,
                caminho = a.caminho,
                criadoEm = a.criadoEm
            )
        }

        val response = service.anexar(20L, arquivo, principalSolicitante)

        assertEquals("foto.png", response.nomeOriginal)
        assertEquals("image/png", response.tipoConteudo)
        assertEquals(1024L, response.tamanhoBytes)
        assertTrue(Files.exists(tempDir.resolve(caminhoSalvo)))
    }

    @Test
    fun `RN-018 rejeita mais de 5 anexos no mesmo chamado`() {
        val chamado = criarChamado()
        val arquivo = MockMultipartFile("arquivo", "doc.pdf", "application/pdf", ByteArray(512) { 1 })
        every { chamadoRepository.findById(20L) } returns Optional.of(chamado)
        every { chamadoAnexoRepository.countByChamadoId(20L) } returns 5L

        val ex = assertThrows(BusinessRuleException::class.java) {
            service.anexar(20L, arquivo, principalSolicitante)
        }

        assertEquals("RN-018", ex.codigo)
    }

    @Test
    fun `RN-018 rejeita arquivo maior que 5 MB`() {
        val chamado = criarChamado()
        val arquivoGrande = MockMultipartFile("arquivo", "grande.jpg", "image/jpeg", ByteArray(5 * 1024 * 1024 + 1))
        every { chamadoRepository.findById(20L) } returns Optional.of(chamado)
        every { chamadoAnexoRepository.countByChamadoId(20L) } returns 0L

        val ex = assertThrows(BusinessRuleException::class.java) {
            service.anexar(20L, arquivoGrande, principalSolicitante)
        }

        assertEquals("RN-018", ex.codigo)
    }

    @Test
    fun `RN-018 rejeita tipo de arquivo não permitido`() {
        val chamado = criarChamado()
        val arquivoExe = MockMultipartFile("arquivo", "script.exe", "application/octet-stream", ByteArray(256) { 1 })
        every { chamadoRepository.findById(20L) } returns Optional.of(chamado)
        every { chamadoAnexoRepository.countByChamadoId(20L) } returns 0L

        val ex = assertThrows(BusinessRuleException::class.java) {
            service.anexar(20L, arquivoExe, principalSolicitante)
        }

        assertEquals("RN-018", ex.codigo)
    }

    @Test
    fun `RN-019 chamado Cancelado ou Fechado não aceita anexos`() {
        val cancelado = criarChamado(status = StatusChamado.CANCELADO)
        val arquivo = MockMultipartFile("arquivo", "foto.jpg", "image/jpeg", ByteArray(256) { 1 })
        every { chamadoRepository.findById(20L) } returns Optional.of(cancelado)

        val ex = assertThrows(BusinessRuleException::class.java) {
            service.anexar(20L, arquivo, principalSolicitante)
        }

        assertEquals("RN-019", ex.codigo)
    }
}

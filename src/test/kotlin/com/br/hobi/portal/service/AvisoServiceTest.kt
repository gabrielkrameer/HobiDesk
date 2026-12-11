package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Aviso
import com.br.hobi.portal.domain.entity.Categoria
import com.br.hobi.portal.domain.entity.Prioridade
import com.br.hobi.portal.domain.entity.Setor
import com.br.hobi.portal.domain.entity.Usuario
import com.br.hobi.portal.domain.enums.PerfilUsuario
import com.br.hobi.portal.domain.enums.TipoAviso
import com.br.hobi.portal.dto.aviso.AvisoRequest
import com.br.hobi.portal.exception.BusinessRuleException
import com.br.hobi.portal.repository.AvisoRepository
import com.br.hobi.portal.repository.CategoriaRepository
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
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.Optional

class AvisoServiceTest {

    private lateinit var avisoRepository: AvisoRepository
    private lateinit var categoriaRepository: CategoriaRepository
    private lateinit var usuarioRepository: UsuarioRepository
    private lateinit var avisoService: AvisoService

    private val agoraInstant = Instant.parse("2027-04-01T14:00:00Z")
    private val agoraUtc = OffsetDateTime.ofInstant(agoraInstant, ZoneOffset.UTC)
    private val clock = Clock.fixed(agoraInstant, ZoneOffset.UTC)

    private val setor = Setor(id = 1L, nome = "TI")
    private val prioridade = Prioridade(id = 1L, nome = "Crítica", ordem = 1, horasPrimeiraResposta = 1, horasSolucao = 4)
    private val categoriaSigh = Categoria(id = 3L, nome = "Sistema SIGH", prioridadePadrao = prioridade)
    private val admin = Usuario(id = 1L, nome = "Admin", email = "admin@hobi.com", senhaHash = "h", perfil = PerfilUsuario.ADMIN, setor = setor)
    private val principalAdmin = UsuarioPrincipal.from(admin)

    @BeforeEach
    fun setup() {
        avisoRepository = mockk()
        categoriaRepository = mockk()
        usuarioRepository = mockk()
        avisoService = AvisoService(avisoRepository, categoriaRepository, usuarioRepository, clock)
    }

    @Test
    fun `RN-024 rejeita aviso quando data de término não é posterior à data de início`() {
        val ex = assertThrows(BusinessRuleException::class.java) {
            avisoService.criar(
                AvisoRequest(
                    titulo = "Manutenção programada",
                    mensagem = "Reinício de servidor",
                    tipo = TipoAviso.MANUTENCAO,
                    inicioEm = agoraUtc.plusHours(2),
                    fimEm = agoraUtc.plusHours(1)
                ),
                principalAdmin
            )
        }

        assertEquals("RN-024", ex.codigo)
    }

    @Test
    fun `aviso cria incidente vinculado a categoria com início imediato quando inicioEm é omitido`() {
        every { categoriaRepository.findById(3L) } returns Optional.of(categoriaSigh)
        every { usuarioRepository.findById(1L) } returns Optional.of(admin)
        every { avisoRepository.save(any()) } answers {
            val a = firstArg<Aviso>()
            Aviso(
                id = 10L,
                titulo = a.titulo,
                mensagem = a.mensagem,
                tipo = a.tipo,
                categoria = a.categoria,
                inicioEm = a.inicioEm,
                fimEm = a.fimEm,
                ativo = a.ativo,
                criadoPor = a.criadoPor,
                criadoEm = a.criadoEm
            )
        }

        val response = avisoService.criar(
            AvisoRequest(
                titulo = "Servidor SIGH em manutenção",
                mensagem = "Previsão de retorno às 16h.",
                tipo = TipoAviso.MANUTENCAO,
                categoriaId = 3L,
                fimEm = agoraUtc.plusHours(2)
            ),
            principalAdmin
        )

        assertEquals(10L, response.id)
        assertEquals(agoraUtc, response.inicioEm)
        assertEquals(agoraUtc.plusHours(2), response.fimEm)
        assertEquals("Sistema SIGH", response.categoriaNome)
        assertTrue(response.ativo)
    }

    @Test
    fun `aviso permite encerrar manualmente alterando status para inativo`() {
        val aviso = Aviso(
            id = 10L,
            titulo = "Rede instável",
            mensagem = "Equipe verificando switch principal.",
            tipo = TipoAviso.INCIDENTE,
            inicioEm = agoraUtc.minusHours(1),
            ativo = true,
            criadoPor = admin,
            criadoEm = agoraUtc.minusHours(1)
        )
        every { avisoRepository.findById(10L) } returns Optional.of(aviso)
        every { avisoRepository.save(aviso) } returns aviso

        val response = avisoService.alterarStatus(10L, false)

        assertFalse(response.ativo)
    }
}

package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Categoria
import com.br.hobi.portal.domain.entity.Prioridade
import com.br.hobi.portal.dto.categoria.CategoriaRequest
import com.br.hobi.portal.exception.BusinessRuleException
import com.br.hobi.portal.repository.CategoriaRepository
import com.br.hobi.portal.repository.PrioridadeRepository
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import java.util.Optional

@ExtendWith(MockKExtension::class)
class CategoriaServiceTest {

    @MockK
    lateinit var categoriaRepository: CategoriaRepository

    @MockK
    lateinit var prioridadeRepository: PrioridadeRepository

    @InjectMockKs
    lateinit var categoriaService: CategoriaService

    @Test
    fun `RN-022 listagem para abertura retorna apenas categorias ativas`() {
        val prioridade = Prioridade(id = 1L, nome = "Alta", ordem = 2, horasPrimeiraResposta = 2, horasSolucao = 8)
        val catAtiva = Categoria(id = 10L, nome = "Rede", prioridadePadrao = prioridade, ativo = true)
        every { categoriaRepository.findAllByAtivoTrueOrderByNomeAsc() } returns listOf(catAtiva)

        val resultado = categoriaService.listarAtivasParaAbertura()

        assertEquals(1, resultado.size)
        assertEquals("Rede", resultado.first().nome)
        assertEquals("Alta", resultado.first().prioridadePadraoNome)
    }

    @Test
    fun `RF-05 cria categoria vinculada a prioridade padrão ativa`() {
        val prioridade = Prioridade(id = 2L, nome = "Média", ordem = 3, horasPrimeiraResposta = 4, horasSolucao = 24, ativo = true)
        every { categoriaRepository.existsByNomeIgnoreCase("Telefonia") } returns false
        every { prioridadeRepository.findById(2L) } returns Optional.of(prioridade)
        every { categoriaRepository.save(any()) } answers {
            val c = firstArg<Categoria>()
            Categoria(id = 20L, nome = c.nome, prioridadePadrao = c.prioridadePadrao, ativo = c.ativo)
        }

        val response = categoriaService.criar(CategoriaRequest(nome = "Telefonia", prioridadePadraoId = 2L))

        assertEquals(20L, response.id)
        assertEquals("Telefonia", response.nome)
        assertEquals(2L, response.prioridadePadraoId)
    }

    @Test
    fun `RF-05 impede criar categoria com prioridade padrão inativa`() {
        val prioridadeInativa = Prioridade(id = 3L, nome = "Obsoleta", ordem = 5, horasPrimeiraResposta = 8, horasSolucao = 48, ativo = false)
        every { categoriaRepository.existsByNomeIgnoreCase("Telefonia") } returns false
        every { prioridadeRepository.findById(3L) } returns Optional.of(prioridadeInativa)

        val ex = assertThrows(BusinessRuleException::class.java) {
            categoriaService.criar(CategoriaRequest(nome = "Telefonia", prioridadePadraoId = 3L))
        }

        assertEquals("RN-003", ex.codigo)
    }
}

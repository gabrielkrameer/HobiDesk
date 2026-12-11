package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Prioridade
import com.br.hobi.portal.dto.prioridade.PrioridadeRequest
import com.br.hobi.portal.exception.BusinessRuleException
import com.br.hobi.portal.exception.ConflictException
import com.br.hobi.portal.repository.PrioridadeRepository
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith

@ExtendWith(MockKExtension::class)
class PrioridadeServiceTest {

    @MockK
    lateinit var prioridadeRepository: PrioridadeRepository

    @InjectMockKs
    lateinit var prioridadeService: PrioridadeService

    @Test
    fun `RF-06 cria prioridade com prazos de SLA válidos`() {
        every { prioridadeRepository.existsByNomeIgnoreCase("Urgente") } returns false
        every { prioridadeRepository.save(any()) } answers {
            val p = firstArg<Prioridade>()
            Prioridade(
                id = 5L,
                nome = p.nome,
                ordem = p.ordem,
                horasPrimeiraResposta = p.horasPrimeiraResposta,
                horasSolucao = p.horasSolucao,
                ativo = p.ativo
            )
        }

        val response = prioridadeService.criar(
            PrioridadeRequest(nome = "Urgente", ordem = 1, horasPrimeiraResposta = 1, horasSolucao = 4)
        )

        assertEquals(5L, response.id)
        assertEquals(1, response.horasPrimeiraResposta)
        assertEquals(4, response.horasSolucao)
    }

    @Test
    fun `RN-004 rejeita prioridade quando horas de solução não é maior que primeira resposta`() {
        val ex = assertThrows(BusinessRuleException::class.java) {
            prioridadeService.criar(
                PrioridadeRequest(nome = "Inválida", ordem = 2, horasPrimeiraResposta = 4, horasSolucao = 4)
            )
        }

        assertEquals("RN-004", ex.codigo)
    }

    @Test
    fun `RF-06 rejeita prioridade com nome duplicado`() {
        every { prioridadeRepository.existsByNomeIgnoreCase("Alta") } returns true

        assertThrows(ConflictException::class.java) {
            prioridadeService.criar(
                PrioridadeRequest(nome = "Alta", ordem = 2, horasPrimeiraResposta = 2, horasSolucao = 8)
            )
        }
    }
}

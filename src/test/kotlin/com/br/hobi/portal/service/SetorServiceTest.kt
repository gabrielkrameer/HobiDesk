package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Setor
import com.br.hobi.portal.dto.setor.SetorRequest
import com.br.hobi.portal.exception.ConflictException
import com.br.hobi.portal.exception.ResourceNotFoundException
import com.br.hobi.portal.repository.SetorRepository
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import java.util.Optional

@ExtendWith(MockKExtension::class)
class SetorServiceTest {

    @MockK
    lateinit var setorRepository: SetorRepository

    @InjectMockKs
    lateinit var setorService: SetorService

    @Test
    fun `RF-04 cria setor com nome normalizado`() {
        every { setorRepository.existsByNomeIgnoreCase("Recursos Humanos") } returns false
        every { setorRepository.save(any()) } answers {
            val s = firstArg<Setor>()
            Setor(id = 1L, nome = s.nome, ativo = s.ativo)
        }

        val response = setorService.criar(SetorRequest("  Recursos Humanos  "))

        assertEquals(1L, response.id)
        assertEquals("Recursos Humanos", response.nome)
        assertTrue(response.ativo)
    }

    @Test
    fun `RF-04 impede cadastro de setor duplicado`() {
        every { setorRepository.existsByNomeIgnoreCase("TI") } returns true

        assertThrows(ConflictException::class.java) {
            setorService.criar(SetorRequest("TI"))
        }
    }

    @Test
    fun `RF-04 inativa setor existente`() {
        val setor = Setor(id = 2L, nome = "Financeiro", ativo = true)
        every { setorRepository.findById(2L) } returns Optional.of(setor)
        every { setorRepository.save(setor) } returns setor

        val response = setorService.alterarStatus(2L, false)

        assertFalse(response.ativo)
    }

    @Test
    fun `RF-04 busca por id inexistente lança 404`() {
        every { setorRepository.findById(99L) } returns Optional.empty()

        assertThrows(ResourceNotFoundException::class.java) {
            setorService.buscarPorId(99L)
        }
    }
}

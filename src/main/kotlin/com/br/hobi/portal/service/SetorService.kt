package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Setor
import com.br.hobi.portal.dto.common.PageResponse
import com.br.hobi.portal.dto.setor.SetorRequest
import com.br.hobi.portal.dto.setor.SetorResponse
import com.br.hobi.portal.exception.ConflictException
import com.br.hobi.portal.exception.ResourceNotFoundException
import com.br.hobi.portal.repository.SetorRepository
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class SetorService(
    private val setorRepository: SetorRepository
) {

    @Transactional(readOnly = true)
    fun listar(ativo: Boolean?, pageable: Pageable): PageResponse<SetorResponse> {
        val page = if (ativo != null) {
            setorRepository.findAllByAtivo(ativo, pageable)
        } else {
            setorRepository.findAll(pageable)
        }
        return PageResponse.from(page.map { SetorResponse.from(it) })
    }

    @Transactional(readOnly = true)
    fun listarAtivos(): List<SetorResponse> =
        setorRepository.findAllByAtivoTrueOrderByNomeAsc().map { SetorResponse.from(it) }

    @Transactional(readOnly = true)
    fun buscarPorId(id: Long): SetorResponse {
        val setor = setorRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Setor não encontrado.") }
        return SetorResponse.from(setor)
    }

    @Transactional
    fun criar(request: SetorRequest): SetorResponse {
        val nome = request.nome.trim()
        if (setorRepository.existsByNomeIgnoreCase(nome)) {
            throw ConflictException("Já existe um setor cadastrado com este nome.")
        }
        val salvo = setorRepository.save(Setor(nome = nome, ativo = true))
        return SetorResponse.from(salvo)
    }

    @Transactional
    fun atualizar(id: Long, request: SetorRequest): SetorResponse {
        val setor = setorRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Setor não encontrado.") }

        val nome = request.nome.trim()
        if (setorRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw ConflictException("Já existe outro setor cadastrado com este nome.")
        }

        setor.nome = nome
        return SetorResponse.from(setorRepository.save(setor))
    }

    @Transactional
    fun alterarStatus(id: Long, ativo: Boolean): SetorResponse {
        val setor = setorRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Setor não encontrado.") }
        setor.ativo = ativo
        return SetorResponse.from(setorRepository.save(setor))
    }
}

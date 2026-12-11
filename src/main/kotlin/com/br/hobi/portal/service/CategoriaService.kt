package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Categoria
import com.br.hobi.portal.dto.categoria.CategoriaRequest
import com.br.hobi.portal.dto.categoria.CategoriaResponse
import com.br.hobi.portal.dto.common.PageResponse
import com.br.hobi.portal.exception.BusinessRuleException
import com.br.hobi.portal.exception.ConflictException
import com.br.hobi.portal.exception.ResourceNotFoundException
import com.br.hobi.portal.repository.CategoriaRepository
import com.br.hobi.portal.repository.PrioridadeRepository
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CategoriaService(
    private val categoriaRepository: CategoriaRepository,
    private val prioridadeRepository: PrioridadeRepository
) {

    @Transactional(readOnly = true)
    fun listar(ativo: Boolean?, pageable: Pageable): PageResponse<CategoriaResponse> {
        val page = if (ativo != null) {
            categoriaRepository.findAllByAtivo(ativo, pageable)
        } else {
            categoriaRepository.findAll(pageable)
        }
        return PageResponse.from(page.map { CategoriaResponse.from(it) })
    }

    @Transactional(readOnly = true)
    fun listarAtivasParaAbertura(): List<CategoriaResponse> =
        categoriaRepository.findAllByAtivoTrueOrderByNomeAsc().map { CategoriaResponse.from(it) }

    @Transactional(readOnly = true)
    fun buscarPorId(id: Long): CategoriaResponse {
        val categoria = categoriaRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Categoria não encontrada.") }
        return CategoriaResponse.from(categoria)
    }

    @Transactional
    fun criar(request: CategoriaRequest): CategoriaResponse {
        val nome = request.nome.trim()
        val prioridadeId = requireNotNull(request.prioridadePadraoId)

        if (categoriaRepository.existsByNomeIgnoreCase(nome)) {
            throw ConflictException("Já existe uma categoria cadastrada com este nome.")
        }

        val prioridade = prioridadeRepository.findById(prioridadeId)
            .orElseThrow { ResourceNotFoundException("Prioridade padrão não encontrada.") }

        if (!prioridade.ativo) {
            throw BusinessRuleException("RN-003", "A prioridade padrão da categoria deve estar ativa.")
        }

        val salva = categoriaRepository.save(
            Categoria(
                nome = nome,
                prioridadePadrao = prioridade,
                ativo = true
            )
        )
        return CategoriaResponse.from(salva)
    }

    @Transactional
    fun atualizar(id: Long, request: CategoriaRequest): CategoriaResponse {
        val categoria = categoriaRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Categoria não encontrada.") }

        val nome = request.nome.trim()
        val prioridadeId = requireNotNull(request.prioridadePadraoId)

        if (categoriaRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw ConflictException("Já existe outra categoria cadastrada com este nome.")
        }

        val prioridade = prioridadeRepository.findById(prioridadeId)
            .orElseThrow { ResourceNotFoundException("Prioridade padrão não encontrada.") }

        if (!prioridade.ativo && categoria.prioridadePadrao.id != prioridade.id) {
            throw BusinessRuleException("RN-003", "A prioridade padrão selecionada deve estar ativa.")
        }

        categoria.nome = nome
        categoria.prioridadePadrao = prioridade

        return CategoriaResponse.from(categoriaRepository.save(categoria))
    }

    @Transactional
    fun alterarStatus(id: Long, ativo: Boolean): CategoriaResponse {
        val categoria = categoriaRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Categoria não encontrada.") }
        categoria.ativo = ativo
        return CategoriaResponse.from(categoriaRepository.save(categoria))
    }
}

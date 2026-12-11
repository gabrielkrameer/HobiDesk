package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Prioridade
import com.br.hobi.portal.dto.common.PageResponse
import com.br.hobi.portal.dto.prioridade.PrioridadeRequest
import com.br.hobi.portal.dto.prioridade.PrioridadeResponse
import com.br.hobi.portal.exception.BusinessRuleException
import com.br.hobi.portal.exception.ConflictException
import com.br.hobi.portal.exception.ResourceNotFoundException
import com.br.hobi.portal.repository.PrioridadeRepository
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class PrioridadeService(
    private val prioridadeRepository: PrioridadeRepository
) {

    @Transactional(readOnly = true)
    fun listar(ativo: Boolean?, pageable: Pageable): PageResponse<PrioridadeResponse> {
        val page = if (ativo != null) {
            prioridadeRepository.findAllByAtivo(ativo, pageable)
        } else {
            prioridadeRepository.findAll(pageable)
        }
        return PageResponse.from(page.map { PrioridadeResponse.from(it) })
    }

    @Transactional(readOnly = true)
    fun listarAtivas(): List<PrioridadeResponse> =
        prioridadeRepository.findAllByAtivoTrueOrderByOrdemAsc().map { PrioridadeResponse.from(it) }

    @Transactional(readOnly = true)
    fun buscarPorId(id: Long): PrioridadeResponse {
        val prioridade = prioridadeRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Prioridade não encontrada.") }
        return PrioridadeResponse.from(prioridade)
    }

    @Transactional
    fun criar(request: PrioridadeRequest): PrioridadeResponse {
        val nome = request.nome.trim()
        val ordem = requireNotNull(request.ordem)
        val horasPrimeiraResposta = requireNotNull(request.horasPrimeiraResposta)
        val horasSolucao = requireNotNull(request.horasSolucao)

        validarPrazosSla(horasPrimeiraResposta, horasSolucao)

        if (prioridadeRepository.existsByNomeIgnoreCase(nome)) {
            throw ConflictException("Já existe uma prioridade cadastrada com este nome.")
        }

        val salva = prioridadeRepository.save(
            Prioridade(
                nome = nome,
                ordem = ordem,
                horasPrimeiraResposta = horasPrimeiraResposta,
                horasSolucao = horasSolucao,
                ativo = true
            )
        )
        return PrioridadeResponse.from(salva)
    }

    @Transactional
    fun atualizar(id: Long, request: PrioridadeRequest): PrioridadeResponse {
        val prioridade = prioridadeRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Prioridade não encontrada.") }

        val nome = request.nome.trim()
        val ordem = requireNotNull(request.ordem)
        val horasPrimeiraResposta = requireNotNull(request.horasPrimeiraResposta)
        val horasSolucao = requireNotNull(request.horasSolucao)

        validarPrazosSla(horasPrimeiraResposta, horasSolucao)

        if (prioridadeRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw ConflictException("Já existe outra prioridade cadastrada com este nome.")
        }

        prioridade.nome = nome
        prioridade.ordem = ordem
        prioridade.horasPrimeiraResposta = horasPrimeiraResposta
        prioridade.horasSolucao = horasSolucao

        return PrioridadeResponse.from(prioridadeRepository.save(prioridade))
    }

    @Transactional
    fun alterarStatus(id: Long, ativo: Boolean): PrioridadeResponse {
        val prioridade = prioridadeRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Prioridade não encontrada.") }
        prioridade.ativo = ativo
        return PrioridadeResponse.from(prioridadeRepository.save(prioridade))
    }

    private fun validarPrazosSla(horasPrimeiraResposta: Int, horasSolucao: Int) {
        if (horasPrimeiraResposta <= 0) {
            throw BusinessRuleException("RN-004", "O prazo de primeira resposta deve ser maior que zero.")
        }
        if (horasSolucao <= horasPrimeiraResposta) {
            throw BusinessRuleException(
                "RN-004",
                "O prazo de solução deve ser maior que o prazo de primeira resposta."
            )
        }
    }
}

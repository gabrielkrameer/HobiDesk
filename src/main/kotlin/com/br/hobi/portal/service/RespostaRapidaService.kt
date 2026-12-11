package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Categoria
import com.br.hobi.portal.domain.entity.RespostaRapida
import com.br.hobi.portal.dto.common.PageResponse
import com.br.hobi.portal.dto.respostarapida.RespostaRapidaRequest
import com.br.hobi.portal.dto.respostarapida.RespostaRapidaResponse
import com.br.hobi.portal.exception.ConflictException
import com.br.hobi.portal.exception.ResourceNotFoundException
import com.br.hobi.portal.repository.CategoriaRepository
import com.br.hobi.portal.repository.RespostaRapidaRepository
import com.br.hobi.portal.repository.UsuarioRepository
import com.br.hobi.portal.security.UsuarioPrincipal
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.OffsetDateTime
import java.time.ZoneOffset

@Service
class RespostaRapidaService(
    private val respostaRapidaRepository: RespostaRapidaRepository,
    private val categoriaRepository: CategoriaRepository,
    private val usuarioRepository: UsuarioRepository,
    private val clock: Clock
) {

    @Transactional(readOnly = true)
    fun listarAtivasParaAtendimento(categoriaId: Long?): List<RespostaRapidaResponse> =
        respostaRapidaRepository.findAtivasParaAtendimento(categoriaId)
            .map { RespostaRapidaResponse.from(it) }

    @Transactional(readOnly = true)
    fun listar(ativo: Boolean?, pageable: Pageable): PageResponse<RespostaRapidaResponse> {
        val page = if (ativo != null) {
            respostaRapidaRepository.findAllByAtivo(ativo, pageable)
        } else {
            respostaRapidaRepository.findAll(pageable)
        }
        return PageResponse.from(page.map { RespostaRapidaResponse.from(it) })
    }

    @Transactional(readOnly = true)
    fun buscarPorId(id: Long): RespostaRapidaResponse {
        val resposta = respostaRapidaRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Resposta rápida não encontrada.") }
        return RespostaRapidaResponse.from(resposta)
    }

    @Transactional
    fun criar(request: RespostaRapidaRequest, principal: UsuarioPrincipal): RespostaRapidaResponse {
        val titulo = request.titulo.trim()
        if (respostaRapidaRepository.existsByTituloIgnoreCase(titulo)) {
            throw ConflictException("Já existe uma resposta rápida com este título.")
        }

        val categoria = buscarCategoriaOpcional(request.categoriaId)
        val autor = usuarioRepository.findById(principal.id)
            .orElseThrow { ResourceNotFoundException("Usuário não encontrado.") }

        val salva = respostaRapidaRepository.save(
            RespostaRapida(
                titulo = titulo,
                conteudo = request.conteudo.trim(),
                categoria = categoria,
                ativo = true,
                criadoPor = autor,
                criadoEm = OffsetDateTime.now(clock).withOffsetSameInstant(ZoneOffset.UTC)
            )
        )
        return RespostaRapidaResponse.from(salva)
    }

    @Transactional
    fun atualizar(id: Long, request: RespostaRapidaRequest): RespostaRapidaResponse {
        val resposta = respostaRapidaRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Resposta rápida não encontrada.") }

        val titulo = request.titulo.trim()
        if (respostaRapidaRepository.existsByTituloIgnoreCaseAndIdNot(titulo, id)) {
            throw ConflictException("Já existe outra resposta rápida com este título.")
        }

        val categoria = buscarCategoriaOpcional(request.categoriaId)

        resposta.titulo = titulo
        resposta.conteudo = request.conteudo.trim()
        resposta.categoria = categoria

        return RespostaRapidaResponse.from(respostaRapidaRepository.save(resposta))
    }

    @Transactional
    fun alterarStatus(id: Long, ativo: Boolean): RespostaRapidaResponse {
        val resposta = respostaRapidaRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Resposta rápida não encontrada.") }
        resposta.ativo = ativo
        return RespostaRapidaResponse.from(respostaRapidaRepository.save(resposta))
    }

    private fun buscarCategoriaOpcional(categoriaId: Long?): Categoria? {
        if (categoriaId == null) return null
        return categoriaRepository.findById(categoriaId)
            .orElseThrow { ResourceNotFoundException("Categoria não encontrada.") }
    }
}

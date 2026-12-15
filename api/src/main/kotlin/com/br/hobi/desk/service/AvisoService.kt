package com.br.hobi.desk.service

import com.br.hobi.desk.domain.entity.Aviso
import com.br.hobi.desk.domain.entity.Categoria
import com.br.hobi.desk.dto.aviso.AvisoRequest
import com.br.hobi.desk.dto.aviso.AvisoResponse
import com.br.hobi.desk.dto.common.PageResponse
import com.br.hobi.desk.exception.BusinessRuleException
import com.br.hobi.desk.exception.ResourceNotFoundException
import com.br.hobi.desk.repository.AvisoRepository
import com.br.hobi.desk.repository.CategoriaRepository
import com.br.hobi.desk.repository.UsuarioRepository
import com.br.hobi.desk.security.UsuarioPrincipal
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.OffsetDateTime
import java.time.ZoneOffset

@Service
class AvisoService(
    private val avisoRepository: AvisoRepository,
    private val categoriaRepository: CategoriaRepository,
    private val usuarioRepository: UsuarioRepository,
    private val clock: Clock
) {

    @Transactional(readOnly = true)
    fun listarAtivosNoMomento(categoriaId: Long?): List<AvisoResponse> {
        val agora = agoraUtc()
        return avisoRepository.findAtivosNoMomento(agora, categoriaId)
            .map { AvisoResponse.from(it) }
    }

    @Transactional(readOnly = true)
    fun listar(ativo: Boolean?, pageable: Pageable): PageResponse<AvisoResponse> {
        val page = if (ativo != null) {
            avisoRepository.findAllByAtivo(ativo, pageable)
        } else {
            avisoRepository.findAll(pageable)
        }
        return PageResponse.from(page.map { AvisoResponse.from(it) })
    }

    @Transactional(readOnly = true)
    fun buscarPorId(id: Long): AvisoResponse {
        val aviso = avisoRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Aviso não encontrado.") }
        return AvisoResponse.from(aviso)
    }

    @Transactional
    fun criar(request: AvisoRequest, principal: UsuarioPrincipal): AvisoResponse {
        val agora = agoraUtc()
        val inicioEm = (request.inicioEm ?: agora).withOffsetSameInstant(ZoneOffset.UTC)
        val fimEm = request.fimEm?.withOffsetSameInstant(ZoneOffset.UTC)
        validarPeriodo(inicioEm, fimEm)

        val categoria = buscarCategoriaOpcional(request.categoriaId)
        val autor = usuarioRepository.findById(principal.id)
            .orElseThrow { ResourceNotFoundException("Usuário não encontrado.") }

        val salvo = avisoRepository.save(
            Aviso(
                titulo = request.titulo.trim(),
                mensagem = request.mensagem.trim(),
                tipo = requireNotNull(request.tipo),
                categoria = categoria,
                inicioEm = inicioEm,
                fimEm = fimEm,
                ativo = true,
                criadoPor = autor,
                criadoEm = agora
            )
        )
        return AvisoResponse.from(salvo)
    }

    @Transactional
    fun atualizar(id: Long, request: AvisoRequest): AvisoResponse {
        val aviso = avisoRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Aviso não encontrado.") }

        val inicioEm = (request.inicioEm ?: aviso.inicioEm).withOffsetSameInstant(ZoneOffset.UTC)
        val fimEm = request.fimEm?.withOffsetSameInstant(ZoneOffset.UTC)
        validarPeriodo(inicioEm, fimEm)

        val categoria = buscarCategoriaOpcional(request.categoriaId)

        aviso.titulo = request.titulo.trim()
        aviso.mensagem = request.mensagem.trim()
        aviso.tipo = requireNotNull(request.tipo)
        aviso.categoria = categoria
        aviso.inicioEm = inicioEm
        aviso.fimEm = fimEm

        return AvisoResponse.from(avisoRepository.save(aviso))
    }

    @Transactional
    fun alterarStatus(id: Long, ativo: Boolean): AvisoResponse {
        val aviso = avisoRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Aviso não encontrado.") }
        aviso.ativo = ativo
        return AvisoResponse.from(avisoRepository.save(aviso))
    }

    private fun buscarCategoriaOpcional(categoriaId: Long?): Categoria? {
        if (categoriaId == null) return null
        return categoriaRepository.findById(categoriaId)
            .orElseThrow { ResourceNotFoundException("Categoria não encontrada.") }
    }

    private fun validarPeriodo(inicioEm: OffsetDateTime, fimEm: OffsetDateTime?) {
        if (fimEm != null && !fimEm.isAfter(inicioEm)) {
            throw BusinessRuleException("RN-024", "A data de término do aviso deve ser posterior à data de início.")
        }
    }

    private fun agoraUtc(): OffsetDateTime = OffsetDateTime.now(clock).withOffsetSameInstant(ZoneOffset.UTC)
}

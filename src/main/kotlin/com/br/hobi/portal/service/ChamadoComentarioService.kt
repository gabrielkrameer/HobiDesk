package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.ChamadoComentario
import com.br.hobi.portal.domain.entity.ChamadoHistorico
import com.br.hobi.portal.domain.enums.CampoHistorico
import com.br.hobi.portal.domain.enums.PerfilUsuario
import com.br.hobi.portal.domain.enums.StatusChamado
import com.br.hobi.portal.dto.chamado.ComentarioResponse
import com.br.hobi.portal.dto.chamado.CriarComentarioRequest
import com.br.hobi.portal.exception.BusinessRuleException
import com.br.hobi.portal.exception.ResourceNotFoundException
import com.br.hobi.portal.repository.ChamadoComentarioRepository
import com.br.hobi.portal.repository.ChamadoHistoricoRepository
import com.br.hobi.portal.repository.ChamadoRepository
import com.br.hobi.portal.repository.UsuarioRepository
import com.br.hobi.portal.security.UsuarioPrincipal
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.OffsetDateTime
import java.time.ZoneOffset

@Service
class ChamadoComentarioService(
    private val chamadoRepository: ChamadoRepository,
    private val chamadoComentarioRepository: ChamadoComentarioRepository,
    private val chamadoHistoricoRepository: ChamadoHistoricoRepository,
    private val usuarioRepository: UsuarioRepository,
    private val chamadoSlaService: ChamadoSlaService,
    private val clock: Clock
) {

    @Transactional(readOnly = true)
    fun listar(chamadoId: Long, principal: UsuarioPrincipal): List<ComentarioResponse> {
        val chamado = chamadoRepository.findById(chamadoId)
            .orElseThrow { ResourceNotFoundException("Chamado não encontrado.") }

        if (principal.perfil == PerfilUsuario.SOLICITANTE && chamado.solicitante.id != principal.id) {
            throw ResourceNotFoundException("Chamado não encontrado.")
        }

        val comentarios = if (principal.perfil == PerfilUsuario.SOLICITANTE) {
            chamadoComentarioRepository.findAllByChamadoIdAndInternoFalseOrderByCriadoEmAsc(chamadoId)
        } else {
            chamadoComentarioRepository.findAllByChamadoIdOrderByCriadoEmAsc(chamadoId)
        }
        return comentarios.map { ComentarioResponse.from(it) }
    }

    @Transactional
    fun adicionar(
        chamadoId: Long,
        request: CriarComentarioRequest,
        principal: UsuarioPrincipal
    ): ComentarioResponse {
        val chamado = chamadoRepository.findById(chamadoId)
            .orElseThrow { ResourceNotFoundException("Chamado não encontrado.") }

        if (principal.perfil == PerfilUsuario.SOLICITANTE && chamado.solicitante.id != principal.id) {
            throw ResourceNotFoundException("Chamado não encontrado.")
        }

        if (chamado.status.isFinalizado()) {
            throw BusinessRuleException("RN-019", "Chamado Fechado ou Cancelado não aceita comentários.")
        }

        val autor = usuarioRepository.findById(principal.id)
            .orElseThrow { ResourceNotFoundException("Usuário não encontrado.") }

        val agora = OffsetDateTime.now(clock).withOffsetSameInstant(ZoneOffset.UTC)
        val isSolicitante = principal.perfil == PerfilUsuario.SOLICITANTE
        val internoEfetivo = if (isSolicitante) false else request.interno

        val comentarioSalvo = chamadoComentarioRepository.save(
            ChamadoComentario(
                chamado = chamado,
                autor = autor,
                texto = request.texto.trim(),
                interno = internoEfetivo,
                criadoEm = agora
            )
        )

        // RN-010 + RN-009: Quando o solicitante comenta em chamado AGUARDANDO_SOLICITANTE,
        // encerra a pausa, estende prazo_solucao e retorna automaticamente para EM_ATENDIMENTO.
        if (isSolicitante && chamado.status == StatusChamado.AGUARDANDO_SOLICITANTE) {
            val statusAnterior = chamado.status.name
            chamadoSlaService.encerrarPausaSeAberta(chamado, agora)
            chamado.status = StatusChamado.EM_ATENDIMENTO
            chamadoRepository.save(chamado)

            chamadoHistoricoRepository.save(
                ChamadoHistorico(
                    chamado = chamado,
                    usuario = autor,
                    campo = CampoHistorico.STATUS,
                    valorAnterior = statusAnterior,
                    valorNovo = chamado.status.name,
                    observacao = "Retorno automático após comentário do solicitante.",
                    criadoEm = agora
                )
            )
        }

        return ComentarioResponse.from(comentarioSalvo)
    }
}

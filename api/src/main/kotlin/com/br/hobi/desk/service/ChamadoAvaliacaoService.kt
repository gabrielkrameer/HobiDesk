package com.br.hobi.desk.service

import com.br.hobi.desk.domain.enums.PerfilUsuario
import com.br.hobi.desk.domain.enums.StatusChamado
import com.br.hobi.desk.dto.chamado.AvaliarChamadoRequest
import com.br.hobi.desk.dto.chamado.ChamadoDetalheResponse
import com.br.hobi.desk.exception.BusinessRuleException
import com.br.hobi.desk.exception.ResourceNotFoundException
import com.br.hobi.desk.repository.ChamadoRepository
import com.br.hobi.desk.security.UsuarioPrincipal
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.OffsetDateTime
import java.time.ZoneOffset

@Service
class ChamadoAvaliacaoService(
    private val chamadoRepository: ChamadoRepository,
    private val chamadoService: ChamadoService,
    private val clock: Clock
) {

    @Transactional
    fun avaliar(
        chamadoId: Long,
        request: AvaliarChamadoRequest,
        principal: UsuarioPrincipal
    ): ChamadoDetalheResponse {
        val chamado = chamadoRepository.findById(chamadoId)
            .orElseThrow { ResourceNotFoundException("Chamado não encontrado.") }

        if (principal.perfil != PerfilUsuario.SOLICITANTE) {
            throw BusinessRuleException("RN-015", "Apenas o solicitante pode avaliar o atendimento do chamado.")
        }

        if (chamado.solicitante.id != principal.id) {
            throw ResourceNotFoundException("Chamado não encontrado.")
        }

        if (chamado.status != StatusChamado.FECHADO) {
            throw BusinessRuleException("RN-015", "O chamado só pode ser avaliado depois de estar Fechado.")
        }

        if (chamado.avaliacaoNota != null) {
            throw BusinessRuleException("RN-015", "O chamado só pode ser avaliado uma única vez.")
        }

        val nota = requireNotNull(request.nota)
        if (nota < 1 || nota > 5) {
            throw BusinessRuleException("RN-015", "A nota da avaliação deve ser de 1 a 5.")
        }

        chamado.avaliacaoNota = nota
        chamado.avaliacaoComentario = request.comentario?.trim()?.takeIf { it.isNotEmpty() }
        chamado.avaliadoEm = OffsetDateTime.now(clock).withOffsetSameInstant(ZoneOffset.UTC)

        val salvo = chamadoRepository.save(chamado)
        return chamadoService.montarDetalhe(salvo, principal)
    }
}

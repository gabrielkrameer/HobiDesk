package com.br.hobi.portal.dto.chamado

import com.br.hobi.portal.domain.entity.Chamado
import com.br.hobi.portal.domain.entity.ChamadoAnexo
import com.br.hobi.portal.domain.entity.ChamadoComentario
import com.br.hobi.portal.domain.entity.ChamadoHistorico
import com.br.hobi.portal.domain.enums.CampoHistorico
import com.br.hobi.portal.domain.enums.StatusChamado
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.time.OffsetDateTime

data class AbrirChamadoRequest(
    @field:NotBlank(message = "Título é obrigatório")
    @field:Size(max = 120, message = "Título deve ter no máximo 120 caracteres")
    val titulo: String,

    @field:NotBlank(message = "Descrição é obrigatória")
    val descricao: String,

    @field:NotNull(message = "Categoria é obrigatória")
    val categoriaId: Long?,

    val solicitanteId: Long? = null
)

data class TransferirChamadoRequest(
    @field:NotNull(message = "Novo responsável é obrigatório")
    val novoResponsavelId: Long?,

    @field:NotBlank(message = "Motivo da transferência é obrigatório")
    @field:Size(max = 500, message = "Motivo deve ter no máximo 500 caracteres")
    val motivo: String
)

data class AlterarPrioridadeRequest(
    @field:NotNull(message = "Nova prioridade é obrigatória")
    val novaPrioridadeId: Long?,

    @field:NotBlank(message = "Justificativa é obrigatória")
    @field:Size(max = 500, message = "Justificativa deve ter no máximo 500 caracteres")
    val justificativa: String
)

data class PedirInformacaoRequest(
    @field:NotBlank(message = "Pergunta ao solicitante é obrigatória")
    val pergunta: String
)

data class ResolverChamadoRequest(
    @field:NotBlank(message = "Descrição da solução é obrigatória")
    val solucao: String
)

data class ReabrirChamadoRequest(
    @field:NotBlank(message = "Motivo da reabertura é obrigatório")
    @field:Size(max = 500, message = "Motivo deve ter no máximo 500 caracteres")
    val motivo: String
)

data class CancelarChamadoRequest(
    @field:NotBlank(message = "Motivo do cancelamento é obrigatório")
    @field:Size(max = 500, message = "Motivo deve ter no máximo 500 caracteres")
    val motivo: String
)

data class ChamadoResumoResponse(
    val id: Long,
    val numero: String,
    val titulo: String,
    val status: StatusChamado,
    val categoriaId: Long,
    val categoriaNome: String,
    val prioridadeId: Long,
    val prioridadeNome: String,
    val solicitanteId: Long,
    val solicitanteNome: String,
    val responsavelId: Long?,
    val responsavelNome: String?,
    val abertoEm: OffsetDateTime,
    val prazoPrimeiraResposta: OffsetDateTime,
    val prazoSolucao: OffsetDateTime,
    val atrasado: Boolean,
    val slaEmRisco: Boolean = false
) {
    companion object {
        fun from(chamado: Chamado, atrasado: Boolean, slaEmRisco: Boolean = false): ChamadoResumoResponse = ChamadoResumoResponse(
            id = requireNotNull(chamado.id),
            numero = chamado.numero,
            titulo = chamado.titulo,
            status = chamado.status,
            categoriaId = requireNotNull(chamado.categoria.id),
            categoriaNome = chamado.categoria.nome,
            prioridadeId = requireNotNull(chamado.prioridade.id),
            prioridadeNome = chamado.prioridade.nome,
            solicitanteId = requireNotNull(chamado.solicitante.id),
            solicitanteNome = chamado.solicitante.nome,
            responsavelId = chamado.responsavel?.id,
            responsavelNome = chamado.responsavel?.nome,
            abertoEm = chamado.abertoEm,
            prazoPrimeiraResposta = chamado.prazoPrimeiraResposta,
            prazoSolucao = chamado.prazoSolucao,
            atrasado = atrasado,
            slaEmRisco = slaEmRisco
        )
    }
}

data class ComentarioResponse(
    val id: Long,
    val autorId: Long,
    val autorNome: String,
    val texto: String,
    val interno: Boolean,
    val criadoEm: OffsetDateTime
) {
    companion object {
        fun from(comentario: ChamadoComentario): ComentarioResponse = ComentarioResponse(
            id = requireNotNull(comentario.id),
            autorId = requireNotNull(comentario.autor.id),
            autorNome = comentario.autor.nome,
            texto = comentario.texto,
            interno = comentario.interno,
            criadoEm = comentario.criadoEm
        )
    }
}

data class AnexoResponse(
    val id: Long,
    val enviadoPorId: Long,
    val enviadoPorNome: String,
    val nomeOriginal: String,
    val tipoConteudo: String,
    val tamanhoBytes: Long,
    val criadoEm: OffsetDateTime
) {
    companion object {
        fun from(anexo: ChamadoAnexo): AnexoResponse = AnexoResponse(
            id = requireNotNull(anexo.id),
            enviadoPorId = requireNotNull(anexo.enviadoPor.id),
            enviadoPorNome = anexo.enviadoPor.nome,
            nomeOriginal = anexo.nomeOriginal,
            tipoConteudo = anexo.tipoConteudo,
            tamanhoBytes = anexo.tamanhoBytes,
            criadoEm = anexo.criadoEm
        )
    }
}

data class HistoricoResponse(
    val id: Long,
    val usuarioId: Long?,
    val usuarioNome: String?,
    val campo: CampoHistorico,
    val valorAnterior: String?,
    val valorNovo: String,
    val observacao: String?,
    val criadoEm: OffsetDateTime
) {
    companion object {
        fun from(historico: ChamadoHistorico): HistoricoResponse = HistoricoResponse(
            id = requireNotNull(historico.id),
            usuarioId = historico.usuario?.id,
            usuarioNome = historico.usuario?.nome,
            campo = historico.campo,
            valorAnterior = historico.valorAnterior,
            valorNovo = historico.valorNovo,
            observacao = historico.observacao,
            criadoEm = historico.criadoEm
        )
    }
}

data class ChamadoDetalheResponse(
    val id: Long,
    val numero: String,
    val titulo: String,
    val descricao: String,
    val status: StatusChamado,
    val categoriaId: Long,
    val categoriaNome: String,
    val prioridadeId: Long,
    val prioridadeNome: String,
    val solicitanteId: Long,
    val solicitanteNome: String,
    val registradoPorId: Long,
    val registradoPorNome: String,
    val responsavelId: Long?,
    val responsavelNome: String?,
    val abertoEm: OffsetDateTime,
    val prazoPrimeiraResposta: OffsetDateTime,
    val prazoSolucao: OffsetDateTime,
    val primeiraRespostaEm: OffsetDateTime?,
    val resolvidoEm: OffsetDateTime?,
    val fechadoEm: OffsetDateTime?,
    val solucao: String?,
    val motivoCancelamento: String?,
    val canceladoEm: OffsetDateTime?,
    val avaliacaoNota: Short?,
    val avaliacaoComentario: String?,
    val avaliadoEm: OffsetDateTime?,
    val atrasado: Boolean,
    val slaEmRisco: Boolean = false,
    val comentarios: List<ComentarioResponse>,
    val anexos: List<AnexoResponse>,
    val historico: List<HistoricoResponse>
) {
    companion object {
        fun from(
            chamado: Chamado,
            atrasado: Boolean,
            comentarios: List<ChamadoComentario>,
            anexos: List<ChamadoAnexo>,
            historico: List<ChamadoHistorico>,
            slaEmRisco: Boolean = false
        ): ChamadoDetalheResponse = ChamadoDetalheResponse(
            id = requireNotNull(chamado.id),
            numero = chamado.numero,
            titulo = chamado.titulo,
            descricao = chamado.descricao,
            status = chamado.status,
            categoriaId = requireNotNull(chamado.categoria.id),
            categoriaNome = chamado.categoria.nome,
            prioridadeId = requireNotNull(chamado.prioridade.id),
            prioridadeNome = chamado.prioridade.nome,
            solicitanteId = requireNotNull(chamado.solicitante.id),
            solicitanteNome = chamado.solicitante.nome,
            registradoPorId = requireNotNull(chamado.registradoPor.id),
            registradoPorNome = chamado.registradoPor.nome,
            responsavelId = chamado.responsavel?.id,
            responsavelNome = chamado.responsavel?.nome,
            abertoEm = chamado.abertoEm,
            prazoPrimeiraResposta = chamado.prazoPrimeiraResposta,
            prazoSolucao = chamado.prazoSolucao,
            primeiraRespostaEm = chamado.primeiraRespostaEm,
            resolvidoEm = chamado.resolvidoEm,
            fechadoEm = chamado.fechadoEm,
            solucao = chamado.solucao,
            motivoCancelamento = chamado.motivoCancelamento,
            canceladoEm = chamado.canceladoEm,
            avaliacaoNota = chamado.avaliacaoNota,
            avaliacaoComentario = chamado.avaliacaoComentario,
            avaliadoEm = chamado.avaliadoEm,
            atrasado = atrasado,
            slaEmRisco = slaEmRisco,
            comentarios = comentarios.map { ComentarioResponse.from(it) },
            anexos = anexos.map { AnexoResponse.from(it) },
            historico = historico.map { HistoricoResponse.from(it) }
        )
    }
}

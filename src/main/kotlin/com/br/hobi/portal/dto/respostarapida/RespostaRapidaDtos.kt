package com.br.hobi.portal.dto.respostarapida

import com.br.hobi.portal.domain.entity.RespostaRapida
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.OffsetDateTime

data class RespostaRapidaRequest(
    @field:NotBlank(message = "Título da resposta rápida é obrigatório")
    @field:Size(max = 100, message = "Título deve ter no máximo 100 caracteres")
    val titulo: String,

    @field:NotBlank(message = "Conteúdo da resposta rápida é obrigatório")
    val conteudo: String,

    val categoriaId: Long? = null
)

data class RespostaRapidaResponse(
    val id: Long,
    val titulo: String,
    val conteudo: String,
    val categoriaId: Long?,
    val categoriaNome: String?,
    val ativo: Boolean,
    val criadoPorId: Long,
    val criadoPorNome: String,
    val criadoEm: OffsetDateTime
) {
    companion object {
        fun from(resposta: RespostaRapida): RespostaRapidaResponse = RespostaRapidaResponse(
            id = requireNotNull(resposta.id),
            titulo = resposta.titulo,
            conteudo = resposta.conteudo,
            categoriaId = resposta.categoria?.id,
            categoriaNome = resposta.categoria?.nome,
            ativo = resposta.ativo,
            criadoPorId = requireNotNull(resposta.criadoPor.id),
            criadoPorNome = resposta.criadoPor.nome,
            criadoEm = resposta.criadoEm
        )
    }
}

package com.br.hobi.portal.dto.aviso

import com.br.hobi.portal.domain.entity.Aviso
import com.br.hobi.portal.domain.enums.TipoAviso
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.time.OffsetDateTime

data class AvisoRequest(
    @field:NotBlank(message = "Título do aviso é obrigatório")
    @field:Size(max = 120, message = "Título do aviso deve ter no máximo 120 caracteres")
    val titulo: String,

    @field:NotBlank(message = "Mensagem do aviso é obrigatória")
    val mensagem: String,

    @field:NotNull(message = "Tipo do aviso é obrigatório")
    val tipo: TipoAviso?,

    val categoriaId: Long? = null,

    val inicioEm: OffsetDateTime? = null,

    val fimEm: OffsetDateTime? = null
)

data class AvisoResponse(
    val id: Long,
    val titulo: String,
    val mensagem: String,
    val tipo: TipoAviso,
    val categoriaId: Long?,
    val categoriaNome: String?,
    val inicioEm: OffsetDateTime,
    val fimEm: OffsetDateTime?,
    val ativo: Boolean,
    val criadoPorId: Long,
    val criadoPorNome: String,
    val criadoEm: OffsetDateTime
) {
    companion object {
        fun from(aviso: Aviso): AvisoResponse = AvisoResponse(
            id = requireNotNull(aviso.id),
            titulo = aviso.titulo,
            mensagem = aviso.mensagem,
            tipo = aviso.tipo,
            categoriaId = aviso.categoria?.id,
            categoriaNome = aviso.categoria?.nome,
            inicioEm = aviso.inicioEm,
            fimEm = aviso.fimEm,
            ativo = aviso.ativo,
            criadoPorId = requireNotNull(aviso.criadoPor.id),
            criadoPorNome = aviso.criadoPor.nome,
            criadoEm = aviso.criadoEm
        )
    }
}

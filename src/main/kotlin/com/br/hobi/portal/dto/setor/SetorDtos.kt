package com.br.hobi.portal.dto.setor

import com.br.hobi.portal.domain.entity.Setor
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class SetorRequest(
    @field:NotBlank(message = "Nome do setor é obrigatório")
    @field:Size(max = 80, message = "Nome do setor deve ter no máximo 80 caracteres")
    val nome: String
)

data class SetorResponse(
    val id: Long,
    val nome: String,
    val ativo: Boolean
) {
    companion object {
        fun from(setor: Setor): SetorResponse = SetorResponse(
            id = requireNotNull(setor.id),
            nome = setor.nome,
            ativo = setor.ativo
        )
    }
}

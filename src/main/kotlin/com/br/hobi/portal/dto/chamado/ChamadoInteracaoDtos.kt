package com.br.hobi.portal.dto.chamado

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

data class CriarComentarioRequest(
    @field:NotBlank(message = "Texto do comentário é obrigatório")
    val texto: String,

    val interno: Boolean = false
)

data class AvaliarChamadoRequest(
    @field:NotNull(message = "Nota da avaliação é obrigatória")
    @field:Min(value = 1, message = "Nota deve ser no mínimo 1")
    @field:Max(value = 5, message = "Nota deve ser no máximo 5")
    val nota: Short?,

    @field:Size(max = 500, message = "Comentário da avaliação deve ter no máximo 500 caracteres")
    val comentario: String? = null
)

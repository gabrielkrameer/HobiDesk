package com.br.hobi.desk.dto.common

import jakarta.validation.constraints.NotNull

data class StatusUpdateRequest(
    @field:NotNull(message = "Campo ativo é obrigatório")
    val ativo: Boolean?
)

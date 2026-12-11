package com.br.hobi.desk.domain.enums

enum class StatusChamado {
    ABERTO,
    EM_ATENDIMENTO,
    AGUARDANDO_SOLICITANTE,
    RESOLVIDO,
    FECHADO,
    CANCELADO;

    fun isFinalizado(): Boolean = this == FECHADO || this == CANCELADO

    fun isEmAndamento(): Boolean = this == EM_ATENDIMENTO || this == AGUARDANDO_SOLICITANTE
}

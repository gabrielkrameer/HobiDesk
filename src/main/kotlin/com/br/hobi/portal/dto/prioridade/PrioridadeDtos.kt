package com.br.hobi.portal.dto.prioridade

import com.br.hobi.portal.domain.entity.Prioridade
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

data class PrioridadeRequest(
    @field:NotBlank(message = "Nome da prioridade é obrigatório")
    @field:Size(max = 40, message = "Nome da prioridade deve ter no máximo 40 caracteres")
    val nome: String,

    @field:NotNull(message = "Ordem é obrigatória")
    @field:Min(value = 1, message = "Ordem deve ser maior ou igual a 1")
    val ordem: Int?,

    @field:NotNull(message = "Horas de primeira resposta é obrigatório")
    @field:Min(value = 1, message = "Horas de primeira resposta deve ser maior que zero")
    val horasPrimeiraResposta: Int?,

    @field:NotNull(message = "Horas de solução é obrigatório")
    @field:Min(value = 2, message = "Horas de solução deve ser maior que horas de primeira resposta")
    val horasSolucao: Int?
)

data class PrioridadeResponse(
    val id: Long,
    val nome: String,
    val ordem: Int,
    val horasPrimeiraResposta: Int,
    val horasSolucao: Int,
    val ativo: Boolean
) {
    companion object {
        fun from(prioridade: Prioridade): PrioridadeResponse = PrioridadeResponse(
            id = requireNotNull(prioridade.id),
            nome = prioridade.nome,
            ordem = prioridade.ordem,
            horasPrimeiraResposta = prioridade.horasPrimeiraResposta,
            horasSolucao = prioridade.horasSolucao,
            ativo = prioridade.ativo
        )
    }
}

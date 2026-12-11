package com.br.hobi.portal.dto.categoria

import com.br.hobi.portal.domain.entity.Categoria
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

data class CategoriaRequest(
    @field:NotBlank(message = "Nome da categoria é obrigatório")
    @field:Size(max = 80, message = "Nome da categoria deve ter no máximo 80 caracteres")
    val nome: String,

    @field:NotNull(message = "Prioridade padrão é obrigatória")
    val prioridadePadraoId: Long?
)

data class CategoriaResponse(
    val id: Long,
    val nome: String,
    val prioridadePadraoId: Long,
    val prioridadePadraoNome: String,
    val ativo: Boolean
) {
    companion object {
        fun from(categoria: Categoria): CategoriaResponse = CategoriaResponse(
            id = requireNotNull(categoria.id),
            nome = categoria.nome,
            prioridadePadraoId = requireNotNull(categoria.prioridadePadrao.id),
            prioridadePadraoNome = categoria.prioridadePadrao.nome,
            ativo = categoria.ativo
        )
    }
}

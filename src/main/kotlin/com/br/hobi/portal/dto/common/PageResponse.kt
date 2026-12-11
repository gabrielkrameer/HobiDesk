package com.br.hobi.portal.dto.common

import org.springframework.data.domain.Page

data class PageResponse<T>(
    val conteudo: List<T>,
    val pagina: Int,
    val tamanho: Int,
    val totalElementos: Long,
    val totalPaginas: Int,
    val ultima: Boolean
) {
    companion object {
        fun <T : Any> from(page: Page<T>): PageResponse<T> = PageResponse(
            conteudo = page.content,
            pagina = page.number,
            tamanho = page.size,
            totalElementos = page.totalElements,
            totalPaginas = page.totalPages,
            ultima = page.isLast
        )
    }
}

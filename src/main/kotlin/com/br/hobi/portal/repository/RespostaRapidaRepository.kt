package com.br.hobi.portal.repository

import com.br.hobi.portal.domain.entity.RespostaRapida
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface RespostaRapidaRepository : JpaRepository<RespostaRapida, Long> {
    fun existsByTituloIgnoreCase(titulo: String): Boolean
    fun existsByTituloIgnoreCaseAndIdNot(titulo: String, id: Long): Boolean
    fun findAllByAtivo(ativo: Boolean, pageable: Pageable): Page<RespostaRapida>

    @Query(
        """
        SELECT r FROM RespostaRapida r
        LEFT JOIN FETCH r.categoria
        JOIN FETCH r.criadoPor
        WHERE r.ativo = true
          AND (:categoriaId IS NULL OR r.categoria IS NULL OR r.categoria.id = :categoriaId)
        ORDER BY r.titulo ASC
        """
    )
    fun findAtivasParaAtendimento(categoriaId: Long?): List<RespostaRapida>
}

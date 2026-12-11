package com.br.hobi.portal.repository

import com.br.hobi.portal.domain.entity.Aviso
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.time.OffsetDateTime

interface AvisoRepository : JpaRepository<Aviso, Long> {

    fun findAllByAtivo(ativo: Boolean, pageable: Pageable): Page<Aviso>

    @Query(
        """
        SELECT a FROM Aviso a
        LEFT JOIN FETCH a.categoria
        JOIN FETCH a.criadoPor
        WHERE a.ativo = true
          AND a.inicioEm <= :agora
          AND (a.fimEm IS NULL OR a.fimEm >= :agora)
          AND (:categoriaId IS NULL OR a.categoria IS NULL OR a.categoria.id = :categoriaId)
        ORDER BY
          CASE a.tipo
            WHEN com.br.hobi.portal.domain.enums.TipoAviso.INCIDENTE THEN 1
            WHEN com.br.hobi.portal.domain.enums.TipoAviso.MANUTENCAO THEN 2
            ELSE 3
          END,
          a.inicioEm DESC
        """
    )
    fun findAtivosNoMomento(agora: OffsetDateTime, categoriaId: Long?): List<Aviso>
}

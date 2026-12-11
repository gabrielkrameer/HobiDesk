package com.br.hobi.portal.repository

import com.br.hobi.portal.domain.entity.ChamadoHistorico
import org.springframework.data.jpa.repository.JpaRepository

interface ChamadoHistoricoRepository : JpaRepository<ChamadoHistorico, Long> {
    fun findAllByChamadoIdOrderByCriadoEmAsc(chamadoId: Long): List<ChamadoHistorico>
}

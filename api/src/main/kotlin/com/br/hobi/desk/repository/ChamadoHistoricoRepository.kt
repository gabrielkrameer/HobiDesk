package com.br.hobi.desk.repository

import com.br.hobi.desk.domain.entity.ChamadoHistorico
import org.springframework.data.jpa.repository.JpaRepository

interface ChamadoHistoricoRepository : JpaRepository<ChamadoHistorico, Long> {
    fun findAllByChamadoIdOrderByCriadoEmAsc(chamadoId: Long): List<ChamadoHistorico>
}

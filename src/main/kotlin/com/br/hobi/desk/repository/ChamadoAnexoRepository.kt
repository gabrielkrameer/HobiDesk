package com.br.hobi.desk.repository

import com.br.hobi.desk.domain.entity.ChamadoAnexo
import org.springframework.data.jpa.repository.JpaRepository

interface ChamadoAnexoRepository : JpaRepository<ChamadoAnexo, Long> {
    fun findAllByChamadoIdOrderByCriadoEmAsc(chamadoId: Long): List<ChamadoAnexo>
    fun countByChamadoId(chamadoId: Long): Long
}

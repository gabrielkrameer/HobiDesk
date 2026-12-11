package com.br.hobi.portal.repository

import com.br.hobi.portal.domain.entity.ChamadoAnexo
import org.springframework.data.jpa.repository.JpaRepository

interface ChamadoAnexoRepository : JpaRepository<ChamadoAnexo, Long> {
    fun findAllByChamadoIdOrderByCriadoEmAsc(chamadoId: Long): List<ChamadoAnexo>
    fun countByChamadoId(chamadoId: Long): Long
}

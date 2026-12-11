package com.br.hobi.portal.repository

import com.br.hobi.portal.domain.entity.ChamadoComentario
import org.springframework.data.jpa.repository.JpaRepository

interface ChamadoComentarioRepository : JpaRepository<ChamadoComentario, Long> {
    fun findAllByChamadoIdOrderByCriadoEmAsc(chamadoId: Long): List<ChamadoComentario>
    fun findAllByChamadoIdAndInternoFalseOrderByCriadoEmAsc(chamadoId: Long): List<ChamadoComentario>
}

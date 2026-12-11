package com.br.hobi.portal.repository

import com.br.hobi.portal.domain.entity.ChamadoPausa
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface ChamadoPausaRepository : JpaRepository<ChamadoPausa, Long> {
    fun findFirstByChamadoIdAndFimIsNullOrderByInicioDesc(chamadoId: Long): Optional<ChamadoPausa>
    fun findAllByChamadoIdOrderByInicioAsc(chamadoId: Long): List<ChamadoPausa>
    fun findAllByChamadoIdIn(chamadoIds: Collection<Long>): List<ChamadoPausa>
}

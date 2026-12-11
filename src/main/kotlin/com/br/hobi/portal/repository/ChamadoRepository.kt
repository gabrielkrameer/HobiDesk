package com.br.hobi.portal.repository

import com.br.hobi.portal.domain.entity.Chamado
import com.br.hobi.portal.domain.enums.StatusChamado
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import java.time.OffsetDateTime

interface ChamadoRepository : JpaRepository<Chamado, Long>, JpaSpecificationExecutor<Chamado> {
    fun existsByResponsavelIdAndStatusIn(responsavelId: Long, statuses: Collection<StatusChamado>): Boolean
    fun findAllByStatusAndResolvidoEmBefore(status: StatusChamado, limite: OffsetDateTime): List<Chamado>
}

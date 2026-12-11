package com.br.hobi.portal.repository

import com.br.hobi.portal.domain.entity.SequenciaChamado
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import java.util.Optional

interface SequenciaChamadoRepository : JpaRepository<SequenciaChamado, Int> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SequenciaChamado s WHERE s.ano = :ano")
    fun findByAnoForUpdate(ano: Int): Optional<SequenciaChamado>
}

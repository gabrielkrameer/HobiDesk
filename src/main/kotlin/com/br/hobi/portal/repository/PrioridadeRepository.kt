package com.br.hobi.portal.repository

import com.br.hobi.portal.domain.entity.Prioridade
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository

interface PrioridadeRepository : JpaRepository<Prioridade, Long> {
    fun existsByNomeIgnoreCase(nome: String): Boolean
    fun existsByNomeIgnoreCaseAndIdNot(nome: String, id: Long): Boolean
    fun findAllByAtivo(ativo: Boolean, pageable: Pageable): Page<Prioridade>
    fun findAllByAtivoTrueOrderByOrdemAsc(): List<Prioridade>
}

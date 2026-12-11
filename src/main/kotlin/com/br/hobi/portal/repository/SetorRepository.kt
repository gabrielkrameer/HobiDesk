package com.br.hobi.portal.repository

import com.br.hobi.portal.domain.entity.Setor
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository

interface SetorRepository : JpaRepository<Setor, Long> {
    fun existsByNomeIgnoreCase(nome: String): Boolean
    fun existsByNomeIgnoreCaseAndIdNot(nome: String, id: Long): Boolean
    fun findAllByAtivo(ativo: Boolean, pageable: Pageable): Page<Setor>
    fun findAllByAtivoTrueOrderByNomeAsc(): List<Setor>
}

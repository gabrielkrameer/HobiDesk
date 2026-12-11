package com.br.hobi.portal.domain.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "prioridade")
class Prioridade(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(nullable = false, unique = true, length = 40)
    var nome: String,

    @Column(nullable = false)
    var ordem: Int,

    @Column(name = "horas_primeira_resposta", nullable = false)
    var horasPrimeiraResposta: Int,

    @Column(name = "horas_solucao", nullable = false)
    var horasSolucao: Int,

    @Column(nullable = false)
    var ativo: Boolean = true
)

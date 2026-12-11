package com.br.hobi.portal.domain.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "sequencia_chamado")
class SequenciaChamado(
    @Id
    @Column(nullable = false)
    val ano: Int,

    @Column(name = "ultimo_numero", nullable = false)
    var ultimoNumero: Int = 0
)

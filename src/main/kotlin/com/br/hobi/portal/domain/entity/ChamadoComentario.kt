package com.br.hobi.portal.domain.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.time.OffsetDateTime
import java.time.ZoneOffset

@Entity
@Table(name = "chamado_comentario")
class ChamadoComentario(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chamado_id", nullable = false)
    val chamado: Chamado,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autor_id", nullable = false)
    val autor: Usuario,

    @Column(nullable = false, columnDefinition = "TEXT")
    val texto: String,

    @Column(nullable = false)
    val interno: Boolean = false,

    @Column(name = "criado_em", nullable = false)
    val criadoEm: OffsetDateTime = OffsetDateTime.now(ZoneOffset.UTC)
)

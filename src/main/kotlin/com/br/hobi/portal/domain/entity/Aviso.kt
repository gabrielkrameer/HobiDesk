package com.br.hobi.portal.domain.entity

import com.br.hobi.portal.domain.enums.TipoAviso
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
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
@Table(name = "aviso")
class Aviso(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(nullable = false, length = 120)
    var titulo: String,

    @Column(nullable = false, columnDefinition = "TEXT")
    var mensagem: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var tipo: TipoAviso,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id")
    var categoria: Categoria? = null,

    @Column(name = "inicio_em", nullable = false)
    var inicioEm: OffsetDateTime,

    @Column(name = "fim_em")
    var fimEm: OffsetDateTime? = null,

    @Column(nullable = false)
    var ativo: Boolean = true,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "criado_por_id", nullable = false)
    val criadoPor: Usuario,

    @Column(name = "criado_em", nullable = false)
    val criadoEm: OffsetDateTime = OffsetDateTime.now(ZoneOffset.UTC)
)

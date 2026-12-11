package com.br.hobi.portal.domain.entity

import com.br.hobi.portal.domain.enums.CampoHistorico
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
@Table(name = "chamado_historico")
class ChamadoHistorico(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chamado_id", nullable = false)
    val chamado: Chamado,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    val usuario: Usuario? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    val campo: CampoHistorico,

    @Column(name = "valor_anterior", length = 100)
    val valorAnterior: String? = null,

    @Column(name = "valor_novo", nullable = false, length = 100)
    val valorNovo: String,

    @Column(length = 500)
    val observacao: String? = null,

    @Column(name = "criado_em", nullable = false)
    val criadoEm: OffsetDateTime = OffsetDateTime.now(ZoneOffset.UTC)
)

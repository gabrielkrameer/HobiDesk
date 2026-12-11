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
@Table(name = "chamado_anexo")
class ChamadoAnexo(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chamado_id", nullable = false)
    val chamado: Chamado,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enviado_por_id", nullable = false)
    val enviadoPor: Usuario,

    @Column(name = "nome_original", nullable = false, length = 200)
    val nomeOriginal: String,

    @Column(name = "tipo_conteudo", nullable = false, length = 50)
    val tipoConteudo: String,

    @Column(name = "tamanho_bytes", nullable = false)
    val tamanhoBytes: Long,

    @Column(nullable = false, length = 300)
    val caminho: String,

    @Column(name = "criado_em", nullable = false)
    val criadoEm: OffsetDateTime = OffsetDateTime.now(ZoneOffset.UTC)
)

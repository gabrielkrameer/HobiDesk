package com.br.hobi.portal.domain.entity

import com.br.hobi.portal.domain.enums.PerfilUsuario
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
@Table(name = "usuario")
class Usuario(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(nullable = false, length = 120)
    var nome: String,

    @Column(nullable = false, unique = true, length = 160)
    var email: String,

    @Column(name = "senha_hash", nullable = false, length = 100)
    var senhaHash: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var perfil: PerfilUsuario,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "setor_id", nullable = false)
    var setor: Setor,

    @Column(nullable = false)
    var ativo: Boolean = true,

    @Column(name = "criado_em", nullable = false)
    val criadoEm: OffsetDateTime = OffsetDateTime.now(ZoneOffset.UTC)
)

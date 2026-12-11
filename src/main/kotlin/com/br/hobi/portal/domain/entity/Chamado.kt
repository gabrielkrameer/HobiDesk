package com.br.hobi.portal.domain.entity

import com.br.hobi.portal.domain.enums.StatusChamado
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
import jakarta.persistence.Version
import java.time.OffsetDateTime

@Entity
@Table(name = "chamado")
class Chamado(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(nullable = false, unique = true, length = 10)
    val numero: String,

    @Column(nullable = false, length = 120)
    var titulo: String,

    @Column(nullable = false, columnDefinition = "TEXT")
    var descricao: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    var status: StatusChamado = StatusChamado.ABERTO,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    var categoria: Categoria,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prioridade_id", nullable = false)
    var prioridade: Prioridade,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitante_id", nullable = false)
    val solicitante: Usuario,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registrado_por_id", nullable = false)
    val registradoPor: Usuario,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "responsavel_id")
    var responsavel: Usuario? = null,

    @Column(name = "aberto_em", nullable = false)
    val abertoEm: OffsetDateTime,

    @Column(name = "prazo_primeira_resposta", nullable = false)
    var prazoPrimeiraResposta: OffsetDateTime,

    @Column(name = "prazo_solucao", nullable = false)
    var prazoSolucao: OffsetDateTime,

    @Column(name = "primeira_resposta_em")
    var primeiraRespostaEm: OffsetDateTime? = null,

    @Column(name = "resolvido_em")
    var resolvidoEm: OffsetDateTime? = null,

    @Column(name = "fechado_em")
    var fechadoEm: OffsetDateTime? = null,

    @Column(columnDefinition = "TEXT")
    var solucao: String? = null,

    @Column(name = "motivo_cancelamento", length = 500)
    var motivoCancelamento: String? = null,

    @Column(name = "cancelado_em")
    var canceladoEm: OffsetDateTime? = null,

    @Column(name = "avaliacao_nota")
    var avaliacaoNota: Short? = null,

    @Column(name = "avaliacao_comentario", length = 500)
    var avaliacaoComentario: String? = null,

    @Column(name = "avaliado_em")
    var avaliadoEm: OffsetDateTime? = null,

    @Version
    @Column(nullable = false)
    var version: Int = 0
)

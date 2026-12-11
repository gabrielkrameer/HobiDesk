package com.br.hobi.portal.repository

import com.br.hobi.portal.domain.entity.Chamado
import com.br.hobi.portal.domain.entity.ChamadoPausa
import com.br.hobi.portal.domain.enums.StatusChamado
import jakarta.persistence.criteria.Predicate
import org.springframework.data.jpa.domain.Specification
import java.time.OffsetDateTime

data class ChamadoFiltro(
    val status: StatusChamado? = null,
    val categoriaId: Long? = null,
    val prioridadeId: Long? = null,
    val responsavelId: Long? = null,
    val solicitanteId: Long? = null,
    val abertoInicio: OffsetDateTime? = null,
    val abertoFim: OffsetDateTime? = null,
    val atrasados: Boolean? = null,
    val busca: String? = null
)

object ChamadoSpecification {

    private val STATUS_NAO_ATRASAVEIS = listOf(
        StatusChamado.RESOLVIDO,
        StatusChamado.FECHADO,
        StatusChamado.CANCELADO
    )

    fun comFiltros(filtro: ChamadoFiltro, agora: OffsetDateTime): Specification<Chamado> {
        return Specification { root, query, cb ->
            val predicates = mutableListOf<Predicate>()

            filtro.status?.let {
                predicates.add(cb.equal(root.get<StatusChamado>("status"), it))
            }
            filtro.categoriaId?.let {
                predicates.add(cb.equal(root.get<Any>("categoria").get<Long>("id"), it))
            }
            filtro.prioridadeId?.let {
                predicates.add(cb.equal(root.get<Any>("prioridade").get<Long>("id"), it))
            }
            filtro.responsavelId?.let {
                predicates.add(cb.equal(root.get<Any>("responsavel").get<Long>("id"), it))
            }
            filtro.solicitanteId?.let {
                predicates.add(cb.equal(root.get<Any>("solicitante").get<Long>("id"), it))
            }
            filtro.abertoInicio?.let {
                predicates.add(cb.greaterThanOrEqualTo(root.get("abertoEm"), it))
            }
            filtro.abertoFim?.let {
                predicates.add(cb.lessThanOrEqualTo(root.get("abertoEm"), it))
            }
            filtro.busca?.trim()?.takeIf { it.isNotEmpty() }?.let { termo ->
                val padrao = "%${termo.lowercase()}%"
                predicates.add(
                    cb.or(
                        cb.like(cb.lower(root.get("numero")), padrao),
                        cb.like(cb.lower(root.get("titulo")), padrao),
                        cb.like(cb.lower(root.get("descricao")), padrao)
                    )
                )
            }

            if (filtro.atrasados != null) {
                val abertoOuEmAtendimento = root.get<StatusChamado>("status").`in`(
                    StatusChamado.ABERTO,
                    StatusChamado.EM_ATENDIMENTO
                )
                val atrasadoAtivo = cb.and(
                    abertoOuEmAtendimento,
                    cb.lessThan(root.get("prazoSolucao"), agora)
                )

                val subPausa = query.subquery(Long::class.java)
                val pausaRoot = subPausa.from(ChamadoPausa::class.java)
                subPausa.select(cb.literal(1L)).where(
                    cb.equal(pausaRoot.get<Chamado>("chamado"), root),
                    cb.isNull(pausaRoot.get<OffsetDateTime>("fim")),
                    cb.greaterThan(pausaRoot.get<OffsetDateTime>("inicio"), root.get<OffsetDateTime>("prazoSolucao"))
                )
                val atrasadoAntesDePausar = cb.and(
                    cb.equal(root.get<StatusChamado>("status"), StatusChamado.AGUARDANDO_SOLICITANTE),
                    cb.exists(subPausa)
                )

                val estaAtrasado = cb.and(
                    cb.not(root.get<StatusChamado>("status").`in`(STATUS_NAO_ATRASAVEIS)),
                    cb.or(atrasadoAtivo, atrasadoAntesDePausar)
                )

                if (filtro.atrasados) {
                    predicates.add(estaAtrasado)
                } else {
                    predicates.add(cb.not(estaAtrasado))
                }
            }

            cb.and(*predicates.toTypedArray())
        }
    }
}

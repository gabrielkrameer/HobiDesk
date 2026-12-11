package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Chamado
import com.br.hobi.portal.domain.entity.ChamadoPausa
import com.br.hobi.portal.domain.entity.Prioridade
import com.br.hobi.portal.domain.entity.SequenciaChamado
import com.br.hobi.portal.domain.enums.StatusChamado
import com.br.hobi.portal.repository.ChamadoPausaRepository
import com.br.hobi.portal.repository.SequenciaChamadoRepository
import org.springframework.stereotype.Service
import java.time.Duration
import java.time.OffsetDateTime

@Service
class ChamadoSlaService(
    private val sequenciaChamadoRepository: SequenciaChamadoRepository,
    private val chamadoPausaRepository: ChamadoPausaRepository
) {

    /**
     * RN-002: Gera o próximo número sequencial anual no formato AAAA-NNNNN usando SELECT ... FOR UPDATE.
     */
    fun gerarProximoNumero(ano: Int): String {
        val sequencia = sequenciaChamadoRepository.findByAnoForUpdate(ano)
            .orElseGet { SequenciaChamado(ano = ano, ultimoNumero = 0) }
        sequencia.ultimoNumero += 1
        sequenciaChamadoRepository.save(sequencia)
        return "%04d-%05d".format(ano, sequencia.ultimoNumero)
    }

    /**
     * RN-004: Calcula os prazos iniciais de primeira resposta e solução a partir da abertura e prioridade.
     */
    fun calcularPrazosIniciais(abertoEm: OffsetDateTime, prioridade: Prioridade): Pair<OffsetDateTime, OffsetDateTime> {
        val prazoPrimeiraResposta = abertoEm.plusHours(prioridade.horasPrimeiraResposta.toLong())
        val prazoSolucao = abertoEm.plusHours(prioridade.horasSolucao.toLong())
        return prazoPrimeiraResposta to prazoSolucao
    }

    /**
     * RN-004 + RN-009: Recalcula prazos a partir da abertura quando a prioridade muda,
     * preservando a soma das pausas já encerradas.
     */
    fun recalcularPrazosPorPrioridade(chamado: Chamado, novaPrioridade: Prioridade) {
        val pausasEncerradas = chamado.id?.let { chamadoId ->
            chamadoPausaRepository.findAllByChamadoIdOrderByInicioAsc(chamadoId)
                .filter { it.fim != null }
                .fold(Duration.ZERO) { acc, pausa ->
                    acc.plus(Duration.between(pausa.inicio, pausa.fim))
                }
        } ?: Duration.ZERO

        chamado.prazoPrimeiraResposta = chamado.abertoEm.plusHours(novaPrioridade.horasPrimeiraResposta.toLong())
        chamado.prazoSolucao = chamado.abertoEm
            .plusHours(novaPrioridade.horasSolucao.toLong())
            .plus(pausasEncerradas)
    }

    /**
     * RN-009: Inicia pausa de SLA ao entrar em AGUARDANDO_SOLICITANTE.
     */
    fun iniciarPausa(chamado: Chamado, inicio: OffsetDateTime): ChamadoPausa {
        return chamadoPausaRepository.save(
            ChamadoPausa(
                chamado = chamado,
                inicio = inicio,
                fim = null
            )
        )
    }

    /**
     * RN-009: Encerra a pausa aberta e estende prazoSolucao pela duração pausada.
     */
    fun encerrarPausaSeAberta(chamado: Chamado, fim: OffsetDateTime): Duration {
        val chamadoId = chamado.id ?: return Duration.ZERO
        val pausaAberta = chamadoPausaRepository
            .findFirstByChamadoIdAndFimIsNullOrderByInicioDesc(chamadoId)
            .orElse(null) ?: return Duration.ZERO

        pausaAberta.fim = fim
        chamadoPausaRepository.save(pausaAberta)

        val duracao = Duration.between(pausaAberta.inicio, fim).takeIf { !it.isNegative } ?: Duration.ZERO
        chamado.prazoSolucao = chamado.prazoSolucao.plus(duracao)
        return duracao
    }

    /**
     * RN-023: Um chamado está atrasado quando a hora atual passou do prazo de solução
     * (já estendido pelas pausas) e ele não está RESOLVIDO, FECHADO ou CANCELADO.
     */
    fun estaAtrasado(chamado: Chamado, agora: OffsetDateTime): Boolean {
        if (chamado.status == StatusChamado.RESOLVIDO ||
            chamado.status == StatusChamado.FECHADO ||
            chamado.status == StatusChamado.CANCELADO
        ) {
            return false
        }

        if (chamado.status == StatusChamado.AGUARDANDO_SOLICITANTE) {
            val pausaAberta = chamado.id?.let {
                chamadoPausaRepository.findFirstByChamadoIdAndFimIsNullOrderByInicioDesc(it).orElse(null)
            }
            if (pausaAberta != null) {
                return pausaAberta.inicio.isAfter(chamado.prazoSolucao)
            }
        }

        return agora.isAfter(chamado.prazoSolucao)
    }

    /**
     * Desafio extra (RN-025): Indica que o chamado está com SLA em risco (<= 20% do prazo de solução restante),
     * ainda não atrasado, ativo (ABERTO ou EM_ATENDIMENTO) e não pausado.
     */
    fun estaEmRiscoSla(chamado: Chamado, agora: OffsetDateTime): Boolean {
        if (chamado.status != StatusChamado.ABERTO && chamado.status != StatusChamado.EM_ATENDIMENTO) {
            return false
        }
        if (estaAtrasado(chamado, agora)) {
            return false
        }

        val totalSegundos = Duration.between(chamado.abertoEm, chamado.prazoSolucao).seconds
        if (totalSegundos <= 0L) return false

        val restanteSegundos = Duration.between(agora, chamado.prazoSolucao).seconds
        return restanteSegundos > 0L && (restanteSegundos * 100L <= totalSegundos * PERCENTUAL_RISCO_SLA)
    }

    companion object {
        const val PERCENTUAL_RISCO_SLA = 20L
    }
}

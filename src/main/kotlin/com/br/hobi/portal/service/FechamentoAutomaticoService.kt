package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.ChamadoHistorico
import com.br.hobi.portal.domain.enums.CampoHistorico
import com.br.hobi.portal.domain.enums.StatusChamado
import com.br.hobi.portal.repository.ChamadoHistoricoRepository
import com.br.hobi.portal.repository.ChamadoRepository
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.OffsetDateTime
import java.time.ZoneOffset

@Service
class FechamentoAutomaticoService(
    private val chamadoRepository: ChamadoRepository,
    private val chamadoHistoricoRepository: ChamadoHistoricoRepository,
    private val clock: Clock
) {

    private val logger = LoggerFactory.getLogger(javaClass)

    @Scheduled(cron = "\${app.jobs.fechamento-automatico-cron:0 0 * * * *}")
    @Transactional
    fun fecharChamadosExpirados(): Int {
        val agora = OffsetDateTime.now(clock).withOffsetSameInstant(ZoneOffset.UTC)
        val limite = agora.minusDays(DIAS_PARA_FECHAMENTO_AUTOMATICO)

        val chamadosExpirados = chamadoRepository.findAllByStatusAndResolvidoEmBefore(
            StatusChamado.RESOLVIDO,
            limite
        )

        if (chamadosExpirados.isEmpty()) {
            return 0
        }

        chamadosExpirados.forEach { chamado ->
            val statusAnterior = chamado.status.name
            chamado.status = StatusChamado.FECHADO
            chamado.fechadoEm = agora
            val salvo = chamadoRepository.save(chamado)

            chamadoHistoricoRepository.save(
                ChamadoHistorico(
                    chamado = salvo,
                    usuario = null,
                    campo = CampoHistorico.STATUS,
                    valorAnterior = statusAnterior,
                    valorNovo = salvo.status.name,
                    observacao = "Fechamento automático após $DIAS_PARA_FECHAMENTO_AUTOMATICO dias em status Resolvido.",
                    criadoEm = agora
                )
            )
        }

        logger.info("Rotina automática fechou {} chamado(s) resolvido(s) há mais de {} dias.", chamadosExpirados.size, DIAS_PARA_FECHAMENTO_AUTOMATICO)
        return chamadosExpirados.size
    }

    companion object {
        const val DIAS_PARA_FECHAMENTO_AUTOMATICO = 7L
    }
}

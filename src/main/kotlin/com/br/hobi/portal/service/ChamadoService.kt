package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Chamado
import com.br.hobi.portal.domain.entity.ChamadoComentario
import com.br.hobi.portal.domain.entity.ChamadoHistorico
import com.br.hobi.portal.domain.entity.Usuario
import com.br.hobi.portal.domain.enums.CampoHistorico
import com.br.hobi.portal.domain.enums.PerfilUsuario
import com.br.hobi.portal.domain.enums.StatusChamado
import com.br.hobi.portal.dto.chamado.AbrirChamadoRequest
import com.br.hobi.portal.dto.chamado.AlterarPrioridadeRequest
import com.br.hobi.portal.dto.chamado.CancelarChamadoRequest
import com.br.hobi.portal.dto.chamado.ChamadoDetalheResponse
import com.br.hobi.portal.dto.chamado.ChamadoResumoResponse
import com.br.hobi.portal.dto.chamado.PedirInformacaoRequest
import com.br.hobi.portal.dto.chamado.ReabrirChamadoRequest
import com.br.hobi.portal.dto.chamado.ResolverChamadoRequest
import com.br.hobi.portal.dto.chamado.TransferirChamadoRequest
import com.br.hobi.portal.dto.common.PageResponse
import com.br.hobi.portal.exception.BusinessRuleException
import com.br.hobi.portal.exception.ResourceNotFoundException
import com.br.hobi.portal.repository.CategoriaRepository
import com.br.hobi.portal.repository.ChamadoAnexoRepository
import com.br.hobi.portal.repository.ChamadoComentarioRepository
import com.br.hobi.portal.repository.ChamadoFiltro
import com.br.hobi.portal.repository.ChamadoHistoricoRepository
import com.br.hobi.portal.repository.ChamadoRepository
import com.br.hobi.portal.repository.ChamadoSpecification
import com.br.hobi.portal.repository.PrioridadeRepository
import com.br.hobi.portal.repository.UsuarioRepository
import com.br.hobi.portal.security.UsuarioPrincipal
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.OffsetDateTime
import java.time.ZoneOffset

@Service
class ChamadoService(
    private val chamadoRepository: ChamadoRepository,
    private val categoriaRepository: CategoriaRepository,
    private val prioridadeRepository: PrioridadeRepository,
    private val usuarioRepository: UsuarioRepository,
    private val chamadoComentarioRepository: ChamadoComentarioRepository,
    private val chamadoAnexoRepository: ChamadoAnexoRepository,
    private val chamadoHistoricoRepository: ChamadoHistoricoRepository,
    private val chamadoSlaService: ChamadoSlaService,
    private val clock: Clock
) {

    @Transactional
    fun abrir(request: AbrirChamadoRequest, principal: UsuarioPrincipal): ChamadoDetalheResponse {
        val registradoPor = buscarUsuarioPorId(principal.id)
        val solicitante = resolverSolicitanteAbertura(request.solicitanteId, registradoPor)

        val categoriaId = requireNotNull(request.categoriaId)
        val categoria = categoriaRepository.findById(categoriaId)
            .orElseThrow { ResourceNotFoundException("Categoria não encontrada.") }

        if (!categoria.ativo) {
            throw BusinessRuleException("RN-022", "Categoria inativa não pode ser utilizada para abertura de chamado.")
        }

        val prioridadeInicial = categoria.prioridadePadrao
        val abertoEm = agoraUtc()
        val numero = chamadoSlaService.gerarProximoNumero(abertoEm.year)
        val (prazoPrimeiraResposta, prazoSolucao) = chamadoSlaService.calcularPrazosIniciais(abertoEm, prioridadeInicial)

        val chamado = chamadoRepository.save(
            Chamado(
                numero = numero,
                titulo = request.titulo.trim(),
                descricao = request.descricao.trim(),
                status = StatusChamado.ABERTO,
                categoria = categoria,
                prioridade = prioridadeInicial,
                solicitante = solicitante,
                registradoPor = registradoPor,
                abertoEm = abertoEm,
                prazoPrimeiraResposta = prazoPrimeiraResposta,
                prazoSolucao = prazoSolucao
            )
        )

        return montarDetalhe(chamado, principal)
    }

    @Transactional(readOnly = true)
    fun listar(
        filtro: ChamadoFiltro,
        principal: UsuarioPrincipal,
        pageable: Pageable
    ): PageResponse<ChamadoResumoResponse> {
        val filtroEfetivo = if (principal.perfil == PerfilUsuario.SOLICITANTE) {
            filtro.copy(solicitanteId = principal.id)
        } else {
            filtro
        }

        val agora = agoraUtc()
        val spec = ChamadoSpecification.comFiltros(filtroEfetivo, agora)
        val page = chamadoRepository.findAll(spec, pageable)

        return PageResponse.from(
            page.map { chamado ->
                ChamadoResumoResponse.from(
                    chamado = chamado,
                    atrasado = chamadoSlaService.estaAtrasado(chamado, agora),
                    slaEmRisco = chamadoSlaService.estaEmRiscoSla(chamado, agora)
                )
            }
        )
    }

    @Transactional(readOnly = true)
    fun buscarDetalhe(id: Long, principal: UsuarioPrincipal): ChamadoDetalheResponse {
        val chamado = buscarChamadoVisivel(id, principal)
        return montarDetalhe(chamado, principal)
    }

    @Transactional
    fun assumir(id: Long, principal: UsuarioPrincipal): ChamadoDetalheResponse {
        if (principal.perfil == PerfilUsuario.SOLICITANTE) {
            throw BusinessRuleException("RN-006", "Apenas técnicos ou administradores podem assumir um chamado.")
        }

        val chamado = buscarChamadoPorId(id)
        if (chamado.status != StatusChamado.ABERTO) {
            throw BusinessRuleException("RN-005", "Só é possível assumir chamados com status Aberto.")
        }

        val tecnico = buscarUsuarioPorId(principal.id)
        val agora = agoraUtc()
        val statusAnterior = chamado.status.name
        val responsavelAnterior = chamado.responsavel?.nome

        chamado.responsavel = tecnico
        chamado.status = StatusChamado.EM_ATENDIMENTO
        if (chamado.primeiraRespostaEm == null) {
            chamado.primeiraRespostaEm = agora
        }

        val salvo = chamadoRepository.save(chamado)
        registrarHistorico(salvo, tecnico, CampoHistorico.RESPONSAVEL, responsavelAnterior, tecnico.nome, null, agora)
        registrarHistorico(salvo, tecnico, CampoHistorico.STATUS, statusAnterior, salvo.status.name, null, agora)

        return montarDetalhe(salvo, principal)
    }

    @Transactional
    fun transferir(id: Long, request: TransferirChamadoRequest, principal: UsuarioPrincipal): ChamadoDetalheResponse {
        val chamado = buscarChamadoPorId(id)
        validarNaoFinalizado(chamado)
        validarPodeAlterarChamado(chamado, principal)

        if (chamado.status != StatusChamado.EM_ATENDIMENTO && chamado.status != StatusChamado.AGUARDANDO_SOLICITANTE) {
            throw BusinessRuleException(
                "RN-005",
                "Só é possível transferir chamados em atendimento ou aguardando solicitante."
            )
        }

        val motivo = request.motivo.trim()
        if (motivo.isEmpty()) {
            throw BusinessRuleException("RN-008", "A transferência exige comentário com o motivo.")
        }

        val novoResponsavelId = requireNotNull(request.novoResponsavelId)
        val novoResponsavel = usuarioRepository.findById(novoResponsavelId)
            .orElseThrow { ResourceNotFoundException("Técnico de destino não encontrado.") }

        if (!novoResponsavel.ativo || novoResponsavel.perfil == PerfilUsuario.SOLICITANTE) {
            throw BusinessRuleException("RN-008", "A transferência só pode ser feita para um técnico ou admin ativo.")
        }
        if (chamado.responsavel?.id == novoResponsavel.id) {
            throw BusinessRuleException("RN-008", "O novo responsável deve ser diferente do técnico atual.")
        }

        val ator = buscarUsuarioPorId(principal.id)
        val agora = agoraUtc()
        val responsavelAnterior = chamado.responsavel?.nome

        chamado.responsavel = novoResponsavel
        val salvo = chamadoRepository.save(chamado)

        chamadoComentarioRepository.save(
            ChamadoComentario(
                chamado = salvo,
                autor = ator,
                texto = motivo,
                interno = true,
                criadoEm = agora
            )
        )
        registrarHistorico(
            salvo,
            ator,
            CampoHistorico.RESPONSAVEL,
            responsavelAnterior,
            novoResponsavel.nome,
            motivo,
            agora
        )

        return montarDetalhe(salvo, principal)
    }

    @Transactional
    fun alterarPrioridade(
        id: Long,
        request: AlterarPrioridadeRequest,
        principal: UsuarioPrincipal
    ): ChamadoDetalheResponse {
        if (principal.perfil == PerfilUsuario.SOLICITANTE) {
            throw BusinessRuleException("RN-003", "Apenas técnicos ou administradores podem alterar a prioridade.")
        }

        val chamado = buscarChamadoPorId(id)
        validarNaoFinalizado(chamado)
        validarPodeAlterarChamado(chamado, principal)

        val justificativa = request.justificativa.trim()
        if (justificativa.isEmpty()) {
            throw BusinessRuleException("RN-003", "A alteração de prioridade exige justificativa obrigatória.")
        }

        val novaPrioridadeId = requireNotNull(request.novaPrioridadeId)
        val novaPrioridade = prioridadeRepository.findById(novaPrioridadeId)
            .orElseThrow { ResourceNotFoundException("Prioridade não encontrada.") }

        if (!novaPrioridade.ativo) {
            throw BusinessRuleException("RN-003", "Não é possível atribuir uma prioridade inativa ao chamado.")
        }

        val prioridadeAnterior = chamado.prioridade
        if (prioridadeAnterior.id == novaPrioridade.id) {
            return montarDetalhe(chamado, principal)
        }

        val ator = buscarUsuarioPorId(principal.id)
        val agora = agoraUtc()

        chamado.prioridade = novaPrioridade
        chamadoSlaService.recalcularPrazosPorPrioridade(chamado, novaPrioridade)

        val salvo = chamadoRepository.save(chamado)
        registrarHistorico(
            salvo,
            ator,
            CampoHistorico.PRIORIDADE,
            prioridadeAnterior.nome,
            novaPrioridade.nome,
            justificativa,
            agora
        )

        return montarDetalhe(salvo, principal)
    }

    @Transactional
    fun pedirInformacao(
        id: Long,
        request: PedirInformacaoRequest,
        principal: UsuarioPrincipal
    ): ChamadoDetalheResponse {
        val chamado = buscarChamadoPorId(id)
        validarNaoFinalizado(chamado)
        validarPodeAlterarChamado(chamado, principal)

        if (chamado.status != StatusChamado.EM_ATENDIMENTO) {
            throw BusinessRuleException(
                "RN-005",
                "Só é possível pedir informação quando o chamado está Em atendimento."
            )
        }

        val pergunta = request.pergunta.trim()
        if (pergunta.isEmpty()) {
            throw BusinessRuleException("RN-009", "É obrigatório informar uma pergunta pública ao solicitante.")
        }

        val ator = buscarUsuarioPorId(principal.id)
        val agora = agoraUtc()
        val statusAnterior = chamado.status.name

        chamado.status = StatusChamado.AGUARDANDO_SOLICITANTE
        val salvo = chamadoRepository.save(chamado)

        chamadoComentarioRepository.save(
            ChamadoComentario(
                chamado = salvo,
                autor = ator,
                texto = pergunta,
                interno = false,
                criadoEm = agora
            )
        )
        chamadoSlaService.iniciarPausa(salvo, agora)
        registrarHistorico(salvo, ator, CampoHistorico.STATUS, statusAnterior, salvo.status.name, pergunta, agora)

        return montarDetalhe(salvo, principal)
    }

    @Transactional
    fun resolver(id: Long, request: ResolverChamadoRequest, principal: UsuarioPrincipal): ChamadoDetalheResponse {
        val chamado = buscarChamadoPorId(id)
        validarNaoFinalizado(chamado)
        validarPodeAlterarChamado(chamado, principal)

        if (chamado.status != StatusChamado.EM_ATENDIMENTO) {
            throw BusinessRuleException("RN-005", "Só é possível resolver um chamado que está Em atendimento.")
        }

        val solucao = request.solucao.trim()
        if (solucao.isEmpty()) {
            throw BusinessRuleException("RN-011", "Resolver o chamado exige a descrição da solução.")
        }

        val ator = buscarUsuarioPorId(principal.id)
        val agora = agoraUtc()
        val statusAnterior = chamado.status.name

        chamado.solucao = solucao
        chamado.resolvidoEm = agora
        chamado.status = StatusChamado.RESOLVIDO
        val salvo = chamadoRepository.save(chamado)

        registrarHistorico(salvo, ator, CampoHistorico.STATUS, statusAnterior, salvo.status.name, solucao, agora)

        return montarDetalhe(salvo, principal)
    }

    @Transactional
    fun confirmarSolucao(id: Long, principal: UsuarioPrincipal): ChamadoDetalheResponse {
        val chamado = buscarChamadoDoSolicitante(id, principal, "RN-012", "Apenas o solicitante pode confirmar a solução do chamado.")

        if (chamado.status != StatusChamado.RESOLVIDO) {
            throw BusinessRuleException("RN-005", "Só é possível confirmar a solução de chamados com status Resolvido.")
        }

        val ator = buscarUsuarioPorId(principal.id)
        val agora = agoraUtc()
        val statusAnterior = chamado.status.name

        chamado.status = StatusChamado.FECHADO
        chamado.fechadoEm = agora
        val salvo = chamadoRepository.save(chamado)

        registrarHistorico(salvo, ator, CampoHistorico.STATUS, statusAnterior, salvo.status.name, null, agora)

        return montarDetalhe(salvo, principal)
    }

    @Transactional
    fun reabrir(id: Long, request: ReabrirChamadoRequest, principal: UsuarioPrincipal): ChamadoDetalheResponse {
        val chamado = buscarChamadoDoSolicitante(id, principal, "RN-013", "Apenas o solicitante pode reabrir o chamado.")

        if (chamado.status != StatusChamado.RESOLVIDO) {
            throw BusinessRuleException("RN-005", "Só é possível reabrir chamados com status Resolvido.")
        }

        val motivo = request.motivo.trim()
        if (motivo.isEmpty()) {
            throw BusinessRuleException("RN-013", "Reabrir o chamado exige motivo obrigatório.")
        }

        val ator = buscarUsuarioPorId(principal.id)
        val agora = agoraUtc()
        val statusAnterior = chamado.status.name

        chamado.status = StatusChamado.EM_ATENDIMENTO
        chamado.resolvidoEm = null
        val salvo = chamadoRepository.save(chamado)

        chamadoComentarioRepository.save(
            ChamadoComentario(
                chamado = salvo,
                autor = ator,
                texto = motivo,
                interno = false,
                criadoEm = agora
            )
        )
        registrarHistorico(salvo, ator, CampoHistorico.STATUS, statusAnterior, salvo.status.name, motivo, agora)

        return montarDetalhe(salvo, principal)
    }

    @Transactional
    fun cancelar(id: Long, request: CancelarChamadoRequest, principal: UsuarioPrincipal): ChamadoDetalheResponse {
        val chamado = buscarChamadoDoSolicitante(id, principal, "RN-014", "Apenas o solicitante pode cancelar o chamado.")

        if (chamado.status != StatusChamado.ABERTO || chamado.responsavel != null) {
            throw BusinessRuleException("RN-014", "O chamado só pode ser cancelado enquanto estiver em status Aberto.")
        }

        val motivo = request.motivo.trim()
        if (motivo.isEmpty()) {
            throw BusinessRuleException("RN-014", "Cancelar o chamado exige motivo obrigatório.")
        }

        val ator = buscarUsuarioPorId(principal.id)
        val agora = agoraUtc()
        val statusAnterior = chamado.status.name

        chamado.status = StatusChamado.CANCELADO
        chamado.motivoCancelamento = motivo
        chamado.canceladoEm = agora
        val salvo = chamadoRepository.save(chamado)

        registrarHistorico(salvo, ator, CampoHistorico.STATUS, statusAnterior, salvo.status.name, motivo, agora)

        return montarDetalhe(salvo, principal)
    }

    internal fun buscarChamadoVisivel(id: Long, principal: UsuarioPrincipal): Chamado {
        val chamado = buscarChamadoPorId(id)
        if (principal.perfil == PerfilUsuario.SOLICITANTE && chamado.solicitante.id != principal.id) {
            throw ResourceNotFoundException("Chamado não encontrado.")
        }
        return chamado
    }

    internal fun montarDetalhe(chamado: Chamado, principal: UsuarioPrincipal): ChamadoDetalheResponse {
        val chamadoId = requireNotNull(chamado.id)
        val comentarios = if (principal.perfil == PerfilUsuario.SOLICITANTE) {
            chamadoComentarioRepository.findAllByChamadoIdAndInternoFalseOrderByCriadoEmAsc(chamadoId)
        } else {
            chamadoComentarioRepository.findAllByChamadoIdOrderByCriadoEmAsc(chamadoId)
        }
        val anexos = chamadoAnexoRepository.findAllByChamadoIdOrderByCriadoEmAsc(chamadoId)
        val historico = chamadoHistoricoRepository.findAllByChamadoIdOrderByCriadoEmAsc(chamadoId)
        val agora = agoraUtc()
        val atrasado = chamadoSlaService.estaAtrasado(chamado, agora)
        val slaEmRisco = chamadoSlaService.estaEmRiscoSla(chamado, agora)

        return ChamadoDetalheResponse.from(
            chamado = chamado,
            atrasado = atrasado,
            comentarios = comentarios,
            anexos = anexos,
            historico = historico,
            slaEmRisco = slaEmRisco
        )
    }

    private fun resolverSolicitanteAbertura(solicitanteId: Long?, registradoPor: Usuario): Usuario {
        if (registradoPor.perfil == PerfilUsuario.SOLICITANTE) {
            if (solicitanteId != null && solicitanteId != registradoPor.id) {
                throw BusinessRuleException("RN-001", "O solicitante só pode abrir chamado para si mesmo.")
            }
            return registradoPor
        }

        if (solicitanteId == null || solicitanteId == registradoPor.id) {
            return registradoPor
        }

        val colaborador = usuarioRepository.findById(solicitanteId)
            .orElseThrow { ResourceNotFoundException("Solicitante informado não encontrado.") }

        if (!colaborador.ativo) {
            throw BusinessRuleException("RN-021", "Não é possível abrir chamado para um usuário inativo.")
        }
        return colaborador
    }

    private fun buscarChamadoDoSolicitante(
        id: Long,
        principal: UsuarioPrincipal,
        regraErroPerfil: String,
        mensagemErroPerfil: String
    ): Chamado {
        val chamado = buscarChamadoPorId(id)
        if (principal.perfil != PerfilUsuario.SOLICITANTE) {
            throw BusinessRuleException(regraErroPerfil, mensagemErroPerfil)
        }
        if (chamado.solicitante.id != principal.id) {
            throw ResourceNotFoundException("Chamado não encontrado.")
        }
        return chamado
    }

    private fun validarNaoFinalizado(chamado: Chamado) {
        if (chamado.status.isFinalizado()) {
            throw BusinessRuleException("RN-019", "Chamado Fechado ou Cancelado não aceita alterações.")
        }
    }

    private fun validarPodeAlterarChamado(chamado: Chamado, principal: UsuarioPrincipal) {
        if (principal.perfil == PerfilUsuario.ADMIN) return
        if (principal.perfil == PerfilUsuario.TECNICO && chamado.responsavel?.id == principal.id) return
        throw BusinessRuleException("RN-007", "O técnico só pode alterar chamados dos quais é o responsável.")
    }

    private fun registrarHistorico(
        chamado: Chamado,
        usuario: Usuario?,
        campo: CampoHistorico,
        valorAnterior: String?,
        valorNovo: String,
        observacao: String?,
        criadoEm: OffsetDateTime
    ) {
        chamadoHistoricoRepository.save(
            ChamadoHistorico(
                chamado = chamado,
                usuario = usuario,
                campo = campo,
                valorAnterior = valorAnterior?.take(100),
                valorNovo = valorNovo.take(100),
                observacao = observacao?.take(500),
                criadoEm = criadoEm
            )
        )
    }

    private fun buscarChamadoPorId(id: Long): Chamado =
        chamadoRepository.findById(id).orElseThrow { ResourceNotFoundException("Chamado não encontrado.") }

    private fun buscarUsuarioPorId(id: Long): Usuario =
        usuarioRepository.findById(id).orElseThrow { ResourceNotFoundException("Usuário não encontrado.") }

    private fun agoraUtc(): OffsetDateTime = OffsetDateTime.now(clock).withOffsetSameInstant(ZoneOffset.UTC)
}

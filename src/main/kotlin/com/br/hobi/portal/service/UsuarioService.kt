package com.br.hobi.portal.service

import com.br.hobi.portal.domain.entity.Usuario
import com.br.hobi.portal.domain.enums.PerfilUsuario
import com.br.hobi.portal.domain.enums.StatusChamado
import com.br.hobi.portal.dto.common.PageResponse
import com.br.hobi.portal.dto.usuario.AtualizarUsuarioRequest
import com.br.hobi.portal.dto.usuario.CriarUsuarioRequest
import com.br.hobi.portal.dto.usuario.RedefinirSenhaRequest
import com.br.hobi.portal.dto.usuario.UsuarioResponse
import com.br.hobi.portal.dto.usuario.UsuarioResumoResponse
import com.br.hobi.portal.exception.BusinessRuleException
import com.br.hobi.portal.exception.ConflictException
import com.br.hobi.portal.exception.ResourceNotFoundException
import com.br.hobi.portal.repository.ChamadoRepository
import com.br.hobi.portal.repository.SetorRepository
import com.br.hobi.portal.repository.UsuarioRepository
import org.springframework.data.domain.Pageable
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UsuarioService(
    private val usuarioRepository: UsuarioRepository,
    private val setorRepository: SetorRepository,
    private val chamadoRepository: ChamadoRepository,
    private val passwordEncoder: PasswordEncoder
) {

    @Transactional(readOnly = true)
    fun listar(perfil: PerfilUsuario?, ativo: Boolean?, pageable: Pageable): PageResponse<UsuarioResponse> {
        val page = when {
            perfil != null && ativo != null -> usuarioRepository.findAllByPerfilAndAtivo(perfil, ativo, pageable)
            perfil != null -> usuarioRepository.findAllByPerfil(perfil, pageable)
            ativo != null -> usuarioRepository.findAllByAtivo(ativo, pageable)
            else -> usuarioRepository.findAll(pageable)
        }
        return PageResponse.from(page.map { UsuarioResponse.from(it) })
    }

    @Transactional(readOnly = true)
    fun listarTecnicosAtivos(): List<UsuarioResumoResponse> =
        usuarioRepository.findAllByPerfilInAndAtivoTrueOrderByNomeAsc(
            listOf(PerfilUsuario.TECNICO, PerfilUsuario.ADMIN)
        ).map { UsuarioResumoResponse.from(it) }

    @Transactional(readOnly = true)
    fun listarSolicitantesAtivos(): List<UsuarioResumoResponse> =
        usuarioRepository.findAllByPerfilAndAtivoTrueOrderByNomeAsc(PerfilUsuario.SOLICITANTE)
            .map { UsuarioResumoResponse.from(it) }

    @Transactional(readOnly = true)
    fun buscarPorId(id: Long): UsuarioResponse {
        val usuario = usuarioRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Usuário não encontrado.") }
        return UsuarioResponse.from(usuario)
    }

    @Transactional
    fun criar(request: CriarUsuarioRequest): UsuarioResponse {
        val email = request.email.trim().lowercase()
        val perfil = requireNotNull(request.perfil)
        val setorId = requireNotNull(request.setorId)

        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw ConflictException("Já existe um usuário cadastrado com este e-mail.")
        }

        val setor = setorRepository.findById(setorId)
            .orElseThrow { ResourceNotFoundException("Setor não encontrado.") }

        if (!setor.ativo) {
            throw BusinessRuleException("SETOR_INATIVO", "Não é possível vincular usuário a um setor inativo.")
        }

        val senhaHash = requireNotNull(passwordEncoder.encode(request.senha))
        val salvo = usuarioRepository.save(
            Usuario(
                nome = request.nome.trim(),
                email = email,
                senhaHash = senhaHash,
                perfil = perfil,
                setor = setor,
                ativo = true
            )
        )
        return UsuarioResponse.from(salvo)
    }

    @Transactional
    fun atualizar(id: Long, request: AtualizarUsuarioRequest): UsuarioResponse {
        val usuario = usuarioRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Usuário não encontrado.") }

        val email = request.email.trim().lowercase()
        val novoPerfil = requireNotNull(request.perfil)
        val setorId = requireNotNull(request.setorId)

        if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw ConflictException("Já existe outro usuário cadastrado com este e-mail.")
        }

        val setor = setorRepository.findById(setorId)
            .orElseThrow { ResourceNotFoundException("Setor não encontrado.") }

        if (!setor.ativo && usuario.setor.id != setor.id) {
            throw BusinessRuleException("SETOR_INATIVO", "Não é possível vincular usuário a um setor inativo.")
        }

        if (usuario.perfil != PerfilUsuario.SOLICITANTE && novoPerfil == PerfilUsuario.SOLICITANTE) {
            validarSemChamadosEmAndamento(id, "Não é possível alterar o perfil para SOLICITANTE enquanto o técnico possuir chamados em andamento.")
        }

        usuario.nome = request.nome.trim()
        usuario.email = email
        usuario.perfil = novoPerfil
        usuario.setor = setor

        return UsuarioResponse.from(usuarioRepository.save(usuario))
    }

    @Transactional
    fun alterarStatus(id: Long, ativo: Boolean): UsuarioResponse {
        val usuario = usuarioRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Usuário não encontrado.") }

        if (!ativo && usuario.ativo) {
            validarSemChamadosEmAndamento(
                id,
                "Não é possível inativar um técnico com chamados em andamento. Transfira os chamados antes."
            )
        }

        usuario.ativo = ativo
        return UsuarioResponse.from(usuarioRepository.save(usuario))
    }

    @Transactional
    fun redefinirSenha(id: Long, request: RedefinirSenhaRequest) {
        val usuario = usuarioRepository.findById(id)
            .orElseThrow { ResourceNotFoundException("Usuário não encontrado.") }
        usuario.senhaHash = requireNotNull(passwordEncoder.encode(request.novaSenha))
        usuarioRepository.save(usuario)
    }

    private fun validarSemChamadosEmAndamento(usuarioId: Long, mensagem: String) {
        val possuiChamadosEmAndamento = chamadoRepository.existsByResponsavelIdAndStatusIn(
            usuarioId,
            STATUS_EM_ANDAMENTO
        )
        if (possuiChamadosEmAndamento) {
            throw BusinessRuleException("RN-021", mensagem)
        }
    }

    companion object {
        val STATUS_EM_ANDAMENTO = listOf(
            StatusChamado.EM_ATENDIMENTO,
            StatusChamado.AGUARDANDO_SOLICITANTE
        )
    }
}

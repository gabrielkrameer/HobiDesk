package com.br.hobi.portal.service

import com.br.hobi.portal.dto.auth.AlterarSenhaRequest
import com.br.hobi.portal.dto.auth.LoginRequest
import com.br.hobi.portal.dto.auth.LoginResponse
import com.br.hobi.portal.dto.auth.UsuarioLogadoResponse
import com.br.hobi.portal.exception.BusinessRuleException
import com.br.hobi.portal.exception.ResourceNotFoundException
import com.br.hobi.portal.exception.UnauthorizedException
import com.br.hobi.portal.repository.UsuarioRepository
import com.br.hobi.portal.security.JwtService
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AuthService(
    private val usuarioRepository: UsuarioRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtService: JwtService
) {

    @Transactional(readOnly = true)
    fun login(request: LoginRequest): LoginResponse {
        val usuario = usuarioRepository.findByEmailIgnoreCase(request.email.trim())
            .orElseThrow { UnauthorizedException("E-mail ou senha invÃ¡lidos.") }

        if (!passwordEncoder.matches(request.senha, usuario.senhaHash)) {
            throw UnauthorizedException("E-mail ou senha invÃ¡lidos.")
        }

        if (!usuario.ativo) {
            throw BusinessRuleException("RN-021", "UsuÃ¡rio inativo nÃ£o pode fazer login.")
        }

        val token = jwtService.gerarToken(usuario)
        return LoginResponse(
            token = token,
            expiraEmSegundos = jwtService.expiracaoEmSegundos(),
            usuario = UsuarioLogadoResponse(
                id = requireNotNull(usuario.id),
                nome = usuario.nome,
                email = usuario.email,
                perfil = usuario.perfil,
                setorId = requireNotNull(usuario.setor.id),
                setorNome = usuario.setor.nome
            )
        )
    }

    @Transactional(readOnly = true)
    fun buscarUsuarioLogado(usuarioId: Long): UsuarioLogadoResponse {
        val usuario = usuarioRepository.findById(usuarioId)
            .orElseThrow { ResourceNotFoundException("UsuÃ¡rio nÃ£o encontrado.") }

        return UsuarioLogadoResponse(
            id = requireNotNull(usuario.id),
            nome = usuario.nome,
            email = usuario.email,
            perfil = usuario.perfil,
            setorId = requireNotNull(usuario.setor.id),
            setorNome = usuario.setor.nome
        )
    }

    @Transactional
    fun alterarPropriaSenha(usuarioId: Long, request: AlterarSenhaRequest) {
        val usuario = usuarioRepository.findById(usuarioId)
            .orElseThrow { ResourceNotFoundException("UsuÃ¡rio nÃ£o encontrado.") }

        if (!passwordEncoder.matches(request.senhaAtual, usuario.senhaHash)) {
            throw UnauthorizedException("Senha atual incorreta.")
        }

        val encoded = requireNotNull(passwordEncoder.encode(request.novaSenha))
        usuario.senhaHash = encoded
        usuarioRepository.save(usuario)
    }
}

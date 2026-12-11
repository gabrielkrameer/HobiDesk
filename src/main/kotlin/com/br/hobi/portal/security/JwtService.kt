package com.br.hobi.portal.security

import com.br.hobi.portal.domain.entity.Usuario
import com.br.hobi.portal.domain.enums.PerfilUsuario
import io.jsonwebtoken.Claims
import io.jsonwebtoken.JwtException
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.stereotype.Service
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Date
import javax.crypto.SecretKey

@Service
class JwtService(
    private val jwtProperties: JwtProperties
) {

    private val signingKey: SecretKey by lazy {
        Keys.hmacShaKeyFor(jwtProperties.secret.toByteArray(StandardCharsets.UTF_8))
    }

    fun gerarToken(usuario: Usuario): String {
        val agora = Instant.now()
        val expiracao = agora.plus(jwtProperties.expirationHours, ChronoUnit.HOURS)

        return Jwts.builder()
            .subject(usuario.email)
            .claim("uid", requireNotNull(usuario.id) { "UsuÃ¡rio sem ID persistido" })
            .claim("perfil", usuario.perfil.name)
            .claim("nome", usuario.nome)
            .issuedAt(Date.from(agora))
            .expiration(Date.from(expiracao))
            .signWith(signingKey)
            .compact()
    }

    fun extrairEmail(token: String): String = extrairClaims(token).subject

    fun extrairPerfil(token: String): PerfilUsuario =
        PerfilUsuario.valueOf(extrairClaims(token).get("perfil", String::class.java))

    fun extrairUsuarioId(token: String): Long =
        (extrairClaims(token)["uid"] as Number).toLong()

    fun isTokenValido(token: String): Boolean {
        return try {
            val claims = extrairClaims(token)
            claims.expiration.after(Date())
        } catch (_: JwtException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    fun expiracaoEmSegundos(): Long = jwtProperties.expirationHours * 3600L

    private fun extrairClaims(token: String): Claims =
        Jwts.parser()
            .verifyWith(signingKey)
            .build()
            .parseSignedClaims(token)
            .payload
}

package com.br.hobi.desk.security

import com.br.hobi.desk.domain.entity.Setor
import com.br.hobi.desk.domain.entity.Usuario
import com.br.hobi.desk.domain.enums.PerfilUsuario
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class JwtServiceTest {

    private val jwtService = JwtService(
        JwtProperties(
            secret = "chave-teste-unit-sistema-chamados-ti-com-mais-de-32-bytes!",
            expirationHours = 8
        )
    )

    @Test
    fun `RNF-05 gera e valida token JWT contendo e-mail, id e perfil`() {
        val usuario = Usuario(
            id = 42L,
            nome = "Carlos TÃ©cnico",
            email = "carlos@hobidesk.com",
            senhaHash = "hash",
            perfil = PerfilUsuario.TECNICO,
            setor = Setor(id = 1L, nome = "TI")
        )

        val token = jwtService.gerarToken(usuario)

        assertTrue(jwtService.isTokenValido(token))
        assertEquals("carlos@hobidesk.com", jwtService.extrairEmail(token))
        assertEquals(42L, jwtService.extrairUsuarioId(token))
        assertEquals(PerfilUsuario.TECNICO, jwtService.extrairPerfil(token))
    }

    @Test
    fun `RNF-05 rejeita token adulterado ou malformado`() {
        assertFalse(jwtService.isTokenValido("token.invalido.aqui"))
    }
}

package com.br.hobi.desk

import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
@Disabled("Teste de integração completo — requer PostgreSQL em execução via docker compose up -d")
class HobiDeskApplicationTests {

	@Test
	fun contextLoads() {
	}

}

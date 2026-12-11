package com.br.hobi.portal

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class HobiPortalApplication

fun main(args: Array<String>) {
	runApplication<HobiPortalApplication>(*args)
}

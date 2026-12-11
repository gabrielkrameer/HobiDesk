package com.br.hobi.desk

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class HobiDeskApplication

fun main(args: Array<String>) {
	runApplication<HobiDeskApplication>(*args)
}

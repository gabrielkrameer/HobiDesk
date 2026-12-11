package com.br.hobi.desk.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.storage")
data class StorageProperties(
    val anexosDir: String = "./uploads/anexos"
)

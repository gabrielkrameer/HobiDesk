package com.br.hobi.portal.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.storage")
data class StorageProperties(
    val anexosDir: String = "./uploads/anexos"
)

package com.br.hobi.portal.exception

open class BusinessRuleException(
    val codigo: String,
    override val message: String
) : RuntimeException(message)

class ResourceNotFoundException(
    override val message: String,
    val codigo: String = "RECURSO_NAO_ENCONTRADO"
) : RuntimeException(message)

class UnauthorizedException(
    override val message: String,
    val codigo: String = "NAO_AUTENTICADO"
) : RuntimeException(message)

class ForbiddenException(
    override val message: String,
    val codigo: String = "ACESSO_NEGADO"
) : RuntimeException(message)

class ConflictException(
    override val message: String,
    val codigo: String = "CONFLITO"
) : RuntimeException(message)

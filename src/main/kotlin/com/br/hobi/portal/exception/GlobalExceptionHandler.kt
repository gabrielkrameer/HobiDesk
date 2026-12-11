package com.br.hobi.portal.exception

import jakarta.validation.ConstraintViolationException
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.orm.ObjectOptimisticLockingFailureException
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.AuthenticationException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.multipart.MaxUploadSizeExceededException

@RestControllerAdvice
class GlobalExceptionHandler {

    private val logger = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException): ResponseEntity<ApiErrorResponse> {
        val campos = ex.bindingResult.fieldErrors.map { error ->
            CampoErro(
                campo = error.field,
                mensagem = error.defaultMessage ?: "Valor inválido"
            )
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            ApiErrorResponse(
                codigo = "VALIDACAO",
                mensagem = "Dados inválidos na requisição.",
                campos = campos
            )
        )
    }

    @ExceptionHandler(ConstraintViolationException::class)
    fun handleConstraintViolation(ex: ConstraintViolationException): ResponseEntity<ApiErrorResponse> {
        val campos = ex.constraintViolations.map { violation ->
            CampoErro(
                campo = violation.propertyPath.toString(),
                mensagem = violation.message
            )
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            ApiErrorResponse(
                codigo = "VALIDACAO",
                mensagem = "Parâmetros inválidos na requisição.",
                campos = campos
            )
        )
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadableMessage(ex: HttpMessageNotReadableException): ResponseEntity<ApiErrorResponse> {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            ApiErrorResponse(
                codigo = "REQUISICAO_INVALIDA",
                mensagem = "Corpo da requisição inválido ou malformado."
            )
        )
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun handleTypeMismatch(ex: MethodArgumentTypeMismatchException): ResponseEntity<ApiErrorResponse> {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            ApiErrorResponse(
                codigo = "PARAMETRO_INVALIDO",
                mensagem = "Valor inválido para o parâmetro '${ex.name}'."
            )
        )
    }

    @ExceptionHandler(MaxUploadSizeExceededException::class)
    fun handleMaxUploadSize(ex: MaxUploadSizeExceededException): ResponseEntity<ApiErrorResponse> {
        return ResponseEntity.status(HttpStatusCode.valueOf(422)).body(
            ApiErrorResponse(
                codigo = "RN-018",
                mensagem = "Arquivo excede o limite máximo permitido de 5 MB."
            )
        )
    }

    @ExceptionHandler(BusinessRuleException::class)
    fun handleBusinessRule(ex: BusinessRuleException): ResponseEntity<ApiErrorResponse> {
        return ResponseEntity.status(HttpStatusCode.valueOf(422)).body(
            ApiErrorResponse(
                codigo = ex.codigo,
                mensagem = ex.message
            )
        )
    }

    @ExceptionHandler(ResourceNotFoundException::class)
    fun handleNotFound(ex: ResourceNotFoundException): ResponseEntity<ApiErrorResponse> {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
            ApiErrorResponse(
                codigo = ex.codigo,
                mensagem = ex.message
            )
        )
    }

    @ExceptionHandler(UnauthorizedException::class, AuthenticationException::class)
    fun handleUnauthorized(ex: Exception): ResponseEntity<ApiErrorResponse> {
        val codigo = if (ex is UnauthorizedException) ex.codigo else "NAO_AUTENTICADO"
        val mensagem = if (ex is UnauthorizedException) ex.message else "Credenciais inválidas ou token ausente."
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
            ApiErrorResponse(
                codigo = codigo,
                mensagem = mensagem
            )
        )
    }

    @ExceptionHandler(ForbiddenException::class, AccessDeniedException::class)
    fun handleForbidden(ex: Exception): ResponseEntity<ApiErrorResponse> {
        val codigo = if (ex is ForbiddenException) ex.codigo else "ACESSO_NEGADO"
        val mensagem = if (ex is ForbiddenException) ex.message else "Você não tem permissão para executar esta operação."
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
            ApiErrorResponse(
                codigo = codigo,
                mensagem = mensagem
            )
        )
    }

    @ExceptionHandler(ConflictException::class)
    fun handleConflict(ex: ConflictException): ResponseEntity<ApiErrorResponse> {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
            ApiErrorResponse(
                codigo = ex.codigo,
                mensagem = ex.message
            )
        )
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException::class)
    fun handleOptimisticLock(ex: ObjectOptimisticLockingFailureException): ResponseEntity<ApiErrorResponse> {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
            ApiErrorResponse(
                codigo = "CONFLITO_CONCORRENCIA",
                mensagem = "O registro foi atualizado por outro usuário. Recarregue os dados e tente novamente."
            )
        )
    }

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(ex: Exception): ResponseEntity<ApiErrorResponse> {
        logger.error("Erro interno inesperado", ex)
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
            ApiErrorResponse(
                codigo = "ERRO_INTERNO",
                mensagem = "Erro interno inesperado ao processar a requisição."
            )
        )
    }
}

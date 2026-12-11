package com.br.hobi.desk.exception

data class CampoErro(
    val campo: String,
    val mensagem: String
)

data class ApiErrorResponse(
    val codigo: String,
    val mensagem: String,
    val campos: List<CampoErro> = emptyList()
)

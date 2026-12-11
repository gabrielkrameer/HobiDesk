package com.br.hobi.portal.controller

import com.br.hobi.portal.dto.chamado.AnexoResponse
import com.br.hobi.portal.dto.chamado.AvaliarChamadoRequest
import com.br.hobi.portal.dto.chamado.ChamadoDetalheResponse
import com.br.hobi.portal.dto.chamado.ComentarioResponse
import com.br.hobi.portal.dto.chamado.CriarComentarioRequest
import com.br.hobi.portal.security.UsuarioPrincipal
import com.br.hobi.portal.service.ChamadoAnexoService
import com.br.hobi.portal.service.ChamadoAvaliacaoService
import com.br.hobi.portal.service.ChamadoComentarioService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.core.io.Resource
import org.springframework.http.ContentDisposition
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import java.nio.charset.StandardCharsets

@RestController
@RequestMapping("/api/chamados/{chamadoId}")
@Tag(name = "Chamados — Interações", description = "Comentários, anexos e avaliação de chamados (RF-16, RF-17, RF-22)")
class ChamadoInteracaoController(
    private val chamadoComentarioService: ChamadoComentarioService,
    private val chamadoAnexoService: ChamadoAnexoService,
    private val chamadoAvaliacaoService: ChamadoAvaliacaoService
) {

    @GetMapping("/comentarios")
    @Operation(summary = "Listar comentários do chamado (RF-16, RN-016)")
    fun listarComentarios(
        @PathVariable chamadoId: Long,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<List<ComentarioResponse>> {
        return ResponseEntity.ok(chamadoComentarioService.listar(chamadoId, principal))
    }

    @PostMapping("/comentarios")
    @Operation(summary = "Adicionar comentário ao chamado (RF-16, RN-010, RN-016, RN-019)")
    fun adicionarComentario(
        @PathVariable chamadoId: Long,
        @Valid @RequestBody request: CriarComentarioRequest,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<ComentarioResponse> {
        val criado = chamadoComentarioService.adicionar(chamadoId, request, principal)
        return ResponseEntity.status(HttpStatus.CREATED).body(criado)
    }

    @GetMapping("/anexos")
    @Operation(summary = "Listar anexos do chamado (RF-17)")
    fun listarAnexos(
        @PathVariable chamadoId: Long,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<List<AnexoResponse>> {
        return ResponseEntity.ok(chamadoAnexoService.listar(chamadoId, principal))
    }

    @PostMapping("/anexos", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    @Operation(summary = "Enviar anexo para o chamado — JPG, PNG ou PDF até 5 MB, máx. 5 por chamado (RF-17, RN-018)")
    fun anexarArquivo(
        @PathVariable chamadoId: Long,
        @RequestParam("arquivo") arquivo: MultipartFile,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<AnexoResponse> {
        val criado = chamadoAnexoService.anexar(chamadoId, arquivo, principal)
        return ResponseEntity.status(HttpStatus.CREATED).body(criado)
    }

    @GetMapping("/anexos/{anexoId}/download")
    @Operation(summary = "Baixar arquivo anexo do chamado (RF-17)")
    fun baixarAnexo(
        @PathVariable chamadoId: Long,
        @PathVariable anexoId: Long,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<Resource> {
        val download = chamadoAnexoService.download(chamadoId, anexoId, principal)
        val contentDisposition = ContentDisposition.attachment()
            .filename(download.nomeOriginal, StandardCharsets.UTF_8)
            .build()

        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition.toString())
            .contentType(MediaType.parseMediaType(download.tipoConteudo))
            .contentLength(download.tamanhoBytes)
            .body(download.resource)
    }

    @PostMapping("/avaliacao")
    @PreAuthorize("hasRole('SOLICITANTE')")
    @Operation(summary = "Avaliar atendimento de chamado fechado com nota de 1 a 5 (RF-22, RN-015)")
    fun avaliar(
        @PathVariable chamadoId: Long,
        @Valid @RequestBody request: AvaliarChamadoRequest,
        @AuthenticationPrincipal principal: UsuarioPrincipal
    ): ResponseEntity<ChamadoDetalheResponse> {
        return ResponseEntity.ok(chamadoAvaliacaoService.avaliar(chamadoId, request, principal))
    }
}

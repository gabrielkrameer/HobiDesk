package com.br.hobi.portal.service

import com.br.hobi.portal.config.StorageProperties
import com.br.hobi.portal.domain.entity.Chamado
import com.br.hobi.portal.domain.entity.ChamadoAnexo
import com.br.hobi.portal.domain.enums.PerfilUsuario
import com.br.hobi.portal.dto.chamado.AnexoResponse
import com.br.hobi.portal.exception.BusinessRuleException
import com.br.hobi.portal.exception.ResourceNotFoundException
import com.br.hobi.portal.repository.ChamadoAnexoRepository
import com.br.hobi.portal.repository.ChamadoRepository
import com.br.hobi.portal.repository.UsuarioRepository
import com.br.hobi.portal.security.UsuarioPrincipal
import org.springframework.core.io.Resource
import org.springframework.core.io.UrlResource
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.multipart.MultipartFile
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.time.Clock
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

data class AnexoDownload(
    val nomeOriginal: String,
    val tipoConteudo: String,
    val tamanhoBytes: Long,
    val resource: Resource
)

@Service
class ChamadoAnexoService(
    private val chamadoRepository: ChamadoRepository,
    private val chamadoAnexoRepository: ChamadoAnexoRepository,
    private val usuarioRepository: UsuarioRepository,
    private val storageProperties: StorageProperties,
    private val clock: Clock
) {

    @Transactional(readOnly = true)
    fun listar(chamadoId: Long, principal: UsuarioPrincipal): List<AnexoResponse> {
        buscarChamadoVisivel(chamadoId, principal)
        return chamadoAnexoRepository.findAllByChamadoIdOrderByCriadoEmAsc(chamadoId)
            .map { AnexoResponse.from(it) }
    }

    @Transactional
    fun anexar(
        chamadoId: Long,
        arquivo: MultipartFile,
        principal: UsuarioPrincipal
    ): AnexoResponse {
        val chamado = buscarChamadoVisivel(chamadoId, principal)

        if (chamado.status.isFinalizado()) {
            throw BusinessRuleException("RN-019", "Chamado Fechado ou Cancelado não aceita anexos.")
        }

        val quantidadeAtual = chamadoAnexoRepository.countByChamadoId(chamadoId)
        if (quantidadeAtual >= MAX_ANEXOS_POR_CHAMADO) {
            throw BusinessRuleException("RN-018", "Cada chamado aceita no máximo $MAX_ANEXOS_POR_CHAMADO anexos.")
        }

        if (arquivo.isEmpty || arquivo.size <= 0L) {
            throw BusinessRuleException("RN-018", "O arquivo enviado está vazio.")
        }
        if (arquivo.size > MAX_TAMANHO_BYTES) {
            throw BusinessRuleException("RN-018", "Cada anexo pode ter no máximo 5 MB.")
        }

        val tipoConteudo = arquivo.contentType?.trim()?.lowercase()
        val extensao = TIPOS_PERMITIDOS[tipoConteudo]
            ?: throw BusinessRuleException("RN-018", "Tipo de arquivo não permitido. Aceitos apenas JPG, PNG ou PDF.")

        val autor = usuarioRepository.findById(principal.id)
            .orElseThrow { ResourceNotFoundException("Usuário não encontrado.") }

        val nomeOriginal = (arquivo.originalFilename?.trim()?.takeIf { it.isNotEmpty() } ?: "anexo.$extensao")
            .replace("\\", "/")
            .substringAfterLast("/")
            .take(200)

        val nomeArquivoDisco = "${chamadoId}_${UUID.randomUUID()}.$extensao"
        val diretorioBase = Paths.get(storageProperties.anexosDir).toAbsolutePath().normalize()
        Files.createDirectories(diretorioBase)

        val destino = diretorioBase.resolve(nomeArquivoDisco).normalize()
        require(destino.startsWith(diretorioBase)) { "Caminho de anexo inválido." }

        arquivo.inputStream.use { input ->
            Files.copy(input, destino, StandardCopyOption.REPLACE_EXISTING)
        }

        val salvo = chamadoAnexoRepository.save(
            ChamadoAnexo(
                chamado = chamado,
                enviadoPor = autor,
                nomeOriginal = nomeOriginal,
                tipoConteudo = requireNotNull(tipoConteudo),
                tamanhoBytes = arquivo.size,
                caminho = nomeArquivoDisco,
                criadoEm = OffsetDateTime.now(clock).withOffsetSameInstant(ZoneOffset.UTC)
            )
        )

        return AnexoResponse.from(salvo)
    }

    @Transactional(readOnly = true)
    fun download(chamadoId: Long, anexoId: Long, principal: UsuarioPrincipal): AnexoDownload {
        buscarChamadoVisivel(chamadoId, principal)

        val anexo = chamadoAnexoRepository.findById(anexoId)
            .orElseThrow { ResourceNotFoundException("Anexo não encontrado.") }

        if (anexo.chamado.id != chamadoId) {
            throw ResourceNotFoundException("Anexo não encontrado para este chamado.")
        }

        val diretorioBase: Path = Paths.get(storageProperties.anexosDir).toAbsolutePath().normalize()
        val arquivoPath = diretorioBase.resolve(anexo.caminho).normalize()
        if (!arquivoPath.startsWith(diretorioBase) || !Files.exists(arquivoPath)) {
            throw ResourceNotFoundException("Arquivo físico do anexo não encontrado.")
        }

        val resource = UrlResource(arquivoPath.toUri())
        return AnexoDownload(
            nomeOriginal = anexo.nomeOriginal,
            tipoConteudo = anexo.tipoConteudo,
            tamanhoBytes = anexo.tamanhoBytes,
            resource = resource
        )
    }

    private fun buscarChamadoVisivel(chamadoId: Long, principal: UsuarioPrincipal): Chamado {
        val chamado = chamadoRepository.findById(chamadoId)
            .orElseThrow { ResourceNotFoundException("Chamado não encontrado.") }

        if (principal.perfil == PerfilUsuario.SOLICITANTE && chamado.solicitante.id != principal.id) {
            throw ResourceNotFoundException("Chamado não encontrado.")
        }
        return chamado
    }

    companion object {
        const val MAX_ANEXOS_POR_CHAMADO = 5L
        const val MAX_TAMANHO_BYTES = 5L * 1024L * 1024L
        val TIPOS_PERMITIDOS = mapOf(
            "image/jpeg" to "jpg",
            "image/png" to "png",
            "application/pdf" to "pdf"
        )
    }
}

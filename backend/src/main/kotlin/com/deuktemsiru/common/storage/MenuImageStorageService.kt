package com.deuktemsiru.common.storage

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.util.UUID
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile

@Service
class MenuImageStorageService(
    @Value("\${app.upload.menu-image-dir:uploads/menu-images}")
    private val uploadDir: String,
    private val s3: MenuImageBucket? = null,
) {
    private val root: Path by lazy {
        Paths.get(uploadDir).toAbsolutePath().normalize().also { Files.createDirectories(it) }
    }

    fun save(image: MultipartFile?): String? {
        if (image == null || image.isEmpty) return null

        val type = image.contentType?.substringBefore(';')?.trim()?.lowercase()
        val extension = image.originalFilename?.substringAfterLast('.', "")?.lowercase()
            ?.takeIf { it.isNotBlank() } ?: type?.substringAfter('/')
        val format = if (extension == "jpg") "jpeg" else extension
        require(type == "image/$format" || (type == "image/jpg" && format == "jpeg")) {
            "이미지 확장자와 MIME 형식이 일치하지 않습니다."
        }
        require(hasImageSignature(image, format)) { "이미지 파일 형식이 올바르지 않습니다." }

        val filename = "${UUID.randomUUID()}.$extension"
        if (s3 != null) {
            s3.put(filename, image, "image/$format")
            return "/uploads/menu-images/$filename"
        }
        val target = root.resolve(filename).normalize()
        require(target.startsWith(root)) { "잘못된 파일 경로입니다." }

        image.inputStream.use { Files.copy(it, target) }
        return "/uploads/menu-images/$filename"
    }

    private fun hasImageSignature(image: MultipartFile, format: String?): Boolean {
        val header = image.inputStream.use { it.readNBytes(12) }
        fun matches(offset: Int, vararg magic: Int) =
            header.size >= offset + magic.size &&
                magic.withIndex().all { (i, byte) -> header[offset + i] == byte.toByte() }

        return when (format) {
            "jpeg" -> matches(0, 0xFF, 0xD8, 0xFF)
            "png" -> matches(0, 0x89, 0x50, 0x4E, 0x47, 13, 10, 26, 10)
            "gif" -> matches(0, 0x47, 0x49, 0x46, 0x38) && (matches(4, 0x37, 0x61) || matches(4, 0x39, 0x61))
            "webp" -> matches(0, 0x52, 0x49, 0x46, 0x46) && matches(8, 0x57, 0x45, 0x42, 0x50)
            else -> false
        }
    }
}

package com.deuktemsiru.common.storage

import io.swagger.v3.oas.annotations.Hidden
import jakarta.annotation.PreDestroy
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.http.MediaType
import org.springframework.http.MediaTypeFactory
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import software.amazon.awssdk.core.sync.RequestBody
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.NoSuchKeyException

@Hidden
@RestController
@ConditionalOnProperty(name = ["app.upload.s3.enabled"], havingValue = "true")
class MenuImageBucket(
    @Value("\${app.upload.s3.bucket}") private val bucket: String,
    private val client: S3Client = S3Client.create(),
) {
    init {
        require(bucket.isNotBlank())
    }

    fun put(filename: String, image: MultipartFile, type: String) {
        image.inputStream.use { stream ->
            client.putObject(
                { it.bucket(bucket).key("menu-images/$filename").contentType(type) },
                RequestBody.fromInputStream(stream, image.size),
            )
        }
    }

    @GetMapping("/uploads/menu-images/{filename}")
    fun read(@PathVariable filename: String): ResponseEntity<ByteArray> {
        if (!filename.matches(Regex("[a-f0-9-]{36}[.](jpg|jpeg|png|gif|webp)"))) {
            return ResponseEntity.notFound().build()
        }
        return try {
            val image = client.getObjectAsBytes { it.bucket(bucket).key("menu-images/$filename") }
            ResponseEntity.ok()
                .contentType(MediaTypeFactory.getMediaType(filename).orElse(MediaType.APPLICATION_OCTET_STREAM))
                .body(image.asByteArray())
        } catch (_: NoSuchKeyException) {
            ResponseEntity.notFound().build()
        }
    }

    @PreDestroy
    fun close() = client.close()
}

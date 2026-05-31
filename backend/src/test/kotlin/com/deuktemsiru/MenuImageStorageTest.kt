package com.deuktemsiru

import com.deuktemsiru.common.storage.MenuImageStorageService
import com.deuktemsiru.common.storage.MenuImageBucket
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.URI
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import java.nio.file.Files
import java.nio.file.Path
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import org.springframework.mock.web.MockMultipartFile

class MenuImageStorageTest {
    @Test
    fun `a new instance reads the same bucket path without local files`(@TempDir root: Path) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val objects = mutableMapOf<String, ByteArray>()
        server.createContext("/images/menu-images/") { exchange ->
            exchange.use {
                val path = it.requestURI.path
                if (it.requestMethod == "PUT") {
                    objects[path] = it.requestBody.readBytes()
                    it.sendResponseHeaders(200, -1)
                } else {
                    val data = objects.getValue(path)
                    it.sendResponseHeaders(200, data.size.toLong())
                    it.responseBody.write(data)
                }
            }
        }
        server.start()
        fun client() = S3Client.builder().region(Region.AP_NORTHEAST_2)
            .endpointOverride(URI("http://127.0.0.1:${server.address.port}"))
            .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("test", "test")))
            .forcePathStyle(true).serviceConfiguration { it.chunkedEncodingEnabled(false) }.build()
        try {
            val png = byteArrayOf(0x89.toByte(), 80, 78, 71, 13, 10, 26, 10)
            val url = client().use {
                val storage = MenuImageStorageService(root.toString(), MenuImageBucket("images", it))
                requireNotNull(storage.save(MockMultipartFile("image", "a.png", "image/png", png)))
            }
            client().use {
                val bucket = MenuImageBucket("images", it)
                assertArrayEquals(png, bucket.read(url.substringAfterLast('/')).body)
                org.junit.jupiter.api.Assertions.assertEquals(404, bucket.read("../private").statusCode.value())
            }
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `only matching image metadata and headers are stored`(@TempDir root: Path) {
        val storage = MenuImageStorageService(root.toString())
        val png = byteArrayOf(0x89.toByte(), 80, 78, 71, 13, 10, 26, 10)
        fun save(name: String, mime: String, bytes: ByteArray = png) =
            storage.save(MockMultipartFile("image", name, mime, bytes))

        assertThrows<IllegalArgumentException> { save("a.jpg", "image/jpeg") }
        assertThrows<IllegalArgumentException> { save("a.png", "image/gif") }
        assertThrows<IllegalArgumentException> { save("a.png", "image/png", png.copyOf(4)) }
        val url = requireNotNull(save("a.PNG", "image/png"))
        assertArrayEquals(png, Files.readAllBytes(root.resolve(url.substringAfterLast('/'))))
    }
}

package com.deuktemsiru

import tools.jackson.core.util.DefaultIndenter
import tools.jackson.core.util.DefaultPrettyPrinter
import tools.jackson.databind.JsonNode
import tools.jackson.databind.ObjectMapper
import tools.jackson.databind.node.ArrayNode
import tools.jackson.databind.node.ObjectNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.io.File
import java.util.TreeMap

@SpringBootTest(
    properties = [
        "spring.datasource.url=jdbc:h2:mem:openapi;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.security.dev-endpoints-enabled=true",
    ],
)
@AutoConfigureMockMvc
class OpenApiContractTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Test
    fun `public docs load the OpenAPI schema in Scalar`() {
        mockMvc.perform(get("/docs"))
            .andExpect(status().isOk)
            .andExpect(forwardedUrl("/docs.html"))

        val html = mockMvc.perform(get("/docs.html"))
            .andExpect(status().isOk)
            .andReturn().response.contentAsString
        assertTrue(html.contains("@scalar/api-reference"))
        assertTrue(html.contains("/v3/api-docs"))
    }

    @Test
    fun `exported OpenAPI json is up to date and covers all Android API routes`() {
        val rawJson = mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk)
            .andReturn()
            .response
            .contentAsString

        val canonical = canonicalize(objectMapper.readTree(rawJson))
        val prettyPrinter = DefaultPrettyPrinter().apply {
            indentArraysWith(DefaultIndenter("  ", "\n"))
            indentObjectsWith(DefaultIndenter("  ", "\n"))
        }
        val rendered = objectMapper.writer().with(prettyPrinter).writeValueAsString(canonical) + "\n"

        val specFile = File("../docs/api/openapi.json").canonicalFile
        if (System.getProperty("openapi.update") == "true") {
            specFile.parentFile.mkdirs()
            specFile.writeText(rendered, Charsets.UTF_8)
        } else {
            assertTrue(
                specFile.isFile,
                "docs/api/openapi.json does not exist. Run `./gradlew exportOpenApi` in backend/.",
            )
            assertEquals(
                rendered,
                specFile.readText(Charsets.UTF_8),
                "docs/api/openapi.json is out of date. Run `./gradlew exportOpenApi` in backend/.",
            )
        }

        val pathsNode = canonical.get("paths")
        val documentedRoutes = mutableSetOf<Pair<String, String>>()
        for ((path, methodsNode) in pathsNode.properties()) {
            val normalizedPath = normalizePath(path)
            for ((methodKey, _) in methodsNode.properties()) {
                val method = methodKey.uppercase()
                if (method in HTTP_METHODS) {
                    documentedRoutes += method to normalizedPath
                }
            }
        }

        val androidApiFiles = listOf(
            File("../android-app/buyer/src/main/java/com/example/deuktemsiru_buyer/data/remote/ApiService.kt"),
            File("../android-app/seller/src/main/java/com/example/deuktemsiru_seller/data/remote/ApiService.kt"),
        )
        val missing = mutableListOf<String>()
        for (file in androidApiFiles) {
            assertTrue(file.isFile, "Missing Android ApiService file: ${file.path}")
            val routes = extractRetrofitRoutes(file)
            assertTrue(routes.isNotEmpty(), "No Retrofit routes found in ${file.path}")
            for ((method, path) in routes) {
                if ((method to normalizePath(path)) !in documentedRoutes) {
                    missing += "${file.parentFile.parentFile.parentFile.name}: $method $path"
                }
            }
        }
        assertTrue(
            missing.isEmpty(),
            "Android ApiService routes missing from OpenAPI spec:\n${missing.joinToString("\n")}",
        )
    }

    private fun canonicalize(node: JsonNode): JsonNode = when (node) {
        is ObjectNode -> {
            val sorted = TreeMap<String, JsonNode>()
            for ((key, value) in node.properties()) {
                sorted[key] = canonicalize(value)
            }
            objectMapper.createObjectNode().apply {
                sorted.forEach { (k, v) -> set(k, v) }
            }
        }
        is ArrayNode -> objectMapper.createArrayNode().apply {
            node.forEach { add(canonicalize(it)) }
        }
        else -> node
    }

    private fun extractRetrofitRoutes(file: File): List<Pair<String, String>> {
        val regex = Regex("""@(GET|POST|PUT|PATCH|DELETE)\(\s*"([^"]+)"\s*\)""")
        return regex.findAll(file.readText(Charsets.UTF_8)).map { match ->
            val method = match.groupValues[1]
            val rawPath = match.groupValues[2].trim()
            val normalized = if (rawPath.startsWith("/")) rawPath else "/$rawPath"
            method to normalized
        }.toList()
    }

    private fun normalizePath(path: String): String =
        path.replace(Regex("""\{[^/}]+\}"""), "{}").trimEnd('/')

    companion object {
        private val HTTP_METHODS = setOf("GET", "POST", "PUT", "PATCH", "DELETE")
    }
}

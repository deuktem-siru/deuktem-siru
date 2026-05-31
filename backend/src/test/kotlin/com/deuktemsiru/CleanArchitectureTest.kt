package com.deuktemsiru

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CleanArchitectureTest {
    private val source = File("src/main/kotlin/com/deuktemsiru")
    private val dependencies = linkedMapOf(
        "identity" to emptySet(),
        "store" to setOf("identity"),
        "catalog" to setOf("identity", "store"),
        "cart" to setOf("identity", "catalog"),
        "order" to setOf("identity", "store", "catalog"),
        "review" to setOf("identity", "store", "order"),
        "settlement" to setOf("identity", "store", "order"),
        "notification" to setOf("identity", "store", "catalog", "order"),
    )

    @Test
    fun `every module is registered in dependency order`() {
        val modules = source.resolve("modules").listFiles()!!.filter { it.isDirectory }.map { it.name }.toSet()
        assertEquals(dependencies.keys, modules)
        val earlier = mutableSetOf<String>()
        dependencies.forEach { (module, allowed) ->
            assertTrue(earlier.containsAll(allowed), "$module must depend only on earlier modules")
            earlier.add(module)
        }
    }

    @Test
    fun `modules use only public contracts and maintain inward dependencies`() {
        val violations = mutableListOf<String>()
        for (file in source.walkTopDown().filter { it.extension == "kt" }) {
            val path = file.relativeTo(source).invariantSeparatorsPath
            val pkg = path.substringBeforeLast('/', "").replace('/', '.')
            val lines = file.readLines()
            val expected = listOf("com.deuktemsiru", pkg).filter { it.isNotEmpty() }.joinToString(".")
            assertEquals("package $expected", lines.first { it.startsWith("package ") }, path)
            val module = pkg.removePrefix("modules.").substringBefore('.')
            val layer = pkg.removePrefix("modules.$module.")
            if (pkg.startsWith("modules.")) {
                assertTrue(module in dependencies, path)
                assertTrue(layer.substringBefore('.') in setOf("api", "adapter", "application", "domain"), path)
            } else {
                assertTrue(pkg.substringBefore('.') in setOf("common", "configuration", ""), path)
            }

            lines.forEachIndexed { index, line ->
                if (line.startsWith("package ")) return@forEachIndexed
                val invalid = reference.findAll(line).any { match ->
                    val (target, targetLayer) = match.destructured
                    when {
                        path == "configuration/DataInitializer.kt" -> "@Profile(\"!prod\")" !in lines
                        pkg == "configuration" -> targetLayer != "api" && !(
                            target == "identity" && ".adapter.out.security." in line &&
                                file.name in setOf("SecurityConfig.kt", "WebConfig.kt")
                        )
                        module !in dependencies -> true
                        target != module -> target !in dependencies.getValue(module) || targetLayer !in setOf("api", "domain")
                        layer == "api" -> targetLayer !in setOf("api", "domain")
                        layer == "domain" -> targetLayer !in setOf("api", "domain")
                        layer.startsWith("adapter.inbound") -> ".adapter.out." in line
                        else -> false
                    }
                }
                if (invalid || violatesLayer(layer, line)) violations.add("$path:${index + 1}: $line")
            }
        }
        assertTrue(violations.isEmpty(), violations.joinToString("\n"))
    }

    private fun violatesLayer(layer: String, line: String): Boolean {
        if (layer.startsWith("adapter.inbound") && "@Transactional" in line) return true
        if (layer != "domain" && layer != "api" && !layer.startsWith("application")) return false
        if (layer != "domain" && "jakarta.persistence." in line) return true
        if (layer == "api" && "org.springframework." in line) return true
        return listOf(
            "com.deuktemsiru.configuration.", "io.opentelemetry.", "io.micrometer.",
        ).any { it in line }
    }

    // Fully qualified references as well as imports, including aliased imports.
    private val reference = Regex("""com\.deuktemsiru\.modules\.(\w+)\.(\w+)""")
}

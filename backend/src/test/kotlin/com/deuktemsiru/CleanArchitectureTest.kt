package com.deuktemsiru

import java.io.File
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CleanArchitectureTest {
    @Test
    fun `dependencies point toward application ports and domain`() {
        val source = File("src/main/kotlin/com/deuktemsiru")
        assertTrue(source.resolve("application/port/out").isDirectory)
        assertTrue(source.resolve("adapter/out/persistence").isDirectory)
        val violations = source.walkTopDown().filter { it.extension == "kt" }.flatMap { file ->
            val path = file.relativeTo(source).invariantSeparatorsPath
            file.readLines().mapIndexedNotNull { index, line ->
                val inward = path.startsWith("domain/") || path.startsWith("application/")
                val reverse = inward && line.startsWith("import com.deuktemsiru.adapter.")
                val domain = path.startsWith("domain/") && line.startsWith("import com.deuktemsiru.application.")
                val persistence = path.startsWith("application/") &&
                    ("org.springframework.data.jpa" in line || "jakarta.persistence" in line)
                val telemetryOrWeb = inward && (
                    line.startsWith("import io.opentelemetry.") ||
                        line.startsWith("import io.micrometer.") ||
                        line.startsWith("import org.springframework.web.")
                    )
                val port = path.startsWith("application/port/") && line.startsWith("import org.springframework.")
                val web = path.startsWith("adapter/inbound/") &&
                    (line.startsWith("import com.deuktemsiru.adapter.out.persistence.") || "@Transactional" in line)
                if (reverse || domain || persistence || telemetryOrWeb || port || web) "$path:${index + 1}: $line" else null
            }
        }.toList()
        assertTrue(violations.isEmpty(), violations.joinToString("\n"))
    }
}

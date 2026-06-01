package com.deuktemsiru.configuration

import org.springframework.boot.EnvironmentPostProcessor
import org.springframework.boot.SpringApplication
import org.springframework.core.env.ConfigurableEnvironment
import org.springframework.core.env.MapPropertySource
import java.io.ByteArrayOutputStream

/**
 * Enables OTLP export (OpenObserve-compatible) only when OTEL_EXPORTER_OTLP_ENDPOINT is explicitly configured.
 * Local/test runs without an endpoint keep OTLP exporters disabled so no traffic is sent to localhost:4318.
 */
class OtlpOptInEnvironmentPostProcessor : EnvironmentPostProcessor {

    override fun postProcessEnvironment(environment: ConfigurableEnvironment, application: SpringApplication) {
        val rawEndpoint = environment.getProperty(OTEL_ENDPOINT_ENV)
            ?: environment.getProperty(OTEL_ENDPOINT_PROP)
            ?: return
        val endpoint = rawEndpoint.trim()
        if (endpoint.isEmpty()) return

        val baseUrl = normalizeBaseUrl(endpoint)
        val props = linkedMapOf<String, Any>()
        if (environment.getProperty(SPRING_OTLP_TRACING_ENDPOINT).isNullOrBlank()) {
            props[SPRING_OTLP_TRACING_ENDPOINT] = "$baseUrl/v1/traces"
        }
        if (environment.getProperty(OTEL_TRACING_ENABLED_ENV).isNullOrBlank()) {
            props[SPRING_OTLP_TRACING_ENABLED] = "true"
        }

        if (environment.getProperty(OTEL_METRICS_ENABLED_ENV)?.trim().equals("true", ignoreCase = true)) {
            props[SPRING_OTLP_METRICS_ENABLED] = "true"
            props[SPRING_OTLP_METRICS_URL] = "$baseUrl/v1/metrics"
        }
        if (environment.getProperty(OTEL_LOGS_ENABLED_ENV)?.trim().equals("true", ignoreCase = true)) {
            props[SPRING_OTLP_LOGS_ENABLED] = "true"
            props[SPRING_OTLP_LOGS_ENDPOINT] = "$baseUrl/v1/logs"
        }

        val rawHeaders = environment.getProperty(OTEL_HEADERS_ENV)
            ?: environment.getProperty(OTEL_HEADERS_PROP)
        for ((key, value) in parseHeaders(rawHeaders)) {
            props["$SPRING_OTLP_TRACING_HEADERS[$key]"] = value
            props["$SPRING_OTLP_METRICS_HEADERS[$key]"] = value
            props["$SPRING_OTLP_LOGS_HEADERS[$key]"] = value
        }

        if (props.isNotEmpty()) {
            environment.propertySources.addFirst(MapPropertySource(PROPERTY_SOURCE_NAME, props))
        }
    }

    private fun normalizeBaseUrl(raw: String): String {
        var base = raw.trim().trimEnd('/')
        for (suffix in SIGNAL_SUFFIXES) {
            if (base.endsWith(suffix)) {
                base = base.removeSuffix(suffix)
                break
            }
        }
        return base
    }

    private fun parseHeaders(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = linkedMapOf<String, String>()
        for (entry in raw.split(',')) {
            val trimmed = entry.trim()
            val eqIndex = trimmed.indexOf('=')
            if (eqIndex <= 0) continue
            val key = trimmed.substring(0, eqIndex).trim()
            val value = decodePercentEncoded(trimmed.substring(eqIndex + 1).trim())
            if (key.isNotEmpty()) {
                result[key] = value
            }
        }
        return result
    }

    private fun decodePercentEncoded(input: String): String {
        if ('%' !in input) return input
        val out = ByteArrayOutputStream(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (ch == '%' && i + 2 < input.length) {
                val hi = input[i + 1].digitToIntOrNull(16)
                val lo = input[i + 2].digitToIntOrNull(16)
                if (hi != null && lo != null) {
                    out.write((hi shl 4) or lo)
                    i += 3
                    continue
                }
            }
            out.write(ch.toString().toByteArray(Charsets.UTF_8))
            i += 1
        }
        return out.toString(Charsets.UTF_8)
    }

    companion object {
        const val PROPERTY_SOURCE_NAME = "deuktemsiruOtlpOptIn"
        const val OTEL_ENDPOINT_ENV = "OTEL_EXPORTER_OTLP_ENDPOINT"
        const val OTEL_ENDPOINT_PROP = "otel.exporter.otlp.endpoint"
        const val OTEL_HEADERS_ENV = "OTEL_EXPORTER_OTLP_HEADERS"
        const val OTEL_HEADERS_PROP = "otel.exporter.otlp.headers"
        const val OTEL_TRACING_ENABLED_ENV = "OTEL_TRACING_EXPORT_ENABLED"
        const val OTEL_METRICS_ENABLED_ENV = "OTEL_METRICS_EXPORT_ENABLED"
        const val OTEL_LOGS_ENABLED_ENV = "OTEL_LOGS_EXPORT_ENABLED"
        const val SPRING_OTLP_TRACING_ENDPOINT = "management.opentelemetry.tracing.export.otlp.endpoint"
        const val SPRING_OTLP_TRACING_ENABLED = "management.tracing.export.otlp.enabled"
        const val SPRING_OTLP_TRACING_HEADERS = "management.opentelemetry.tracing.export.otlp.headers"
        const val SPRING_OTLP_METRICS_ENABLED = "management.otlp.metrics.export.enabled"
        const val SPRING_OTLP_METRICS_URL = "management.otlp.metrics.export.url"
        const val SPRING_OTLP_METRICS_HEADERS = "management.otlp.metrics.export.headers"
        const val SPRING_OTLP_LOGS_ENABLED = "management.logging.export.otlp.enabled"
        const val SPRING_OTLP_LOGS_ENDPOINT = "management.opentelemetry.logging.export.otlp.endpoint"
        const val SPRING_OTLP_LOGS_HEADERS = "management.opentelemetry.logging.export.otlp.headers"
        private val SIGNAL_SUFFIXES = listOf("/v1/traces", "/v1/metrics", "/v1/logs")
    }
}

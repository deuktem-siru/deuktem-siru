package com.deuktemsiru.configuration

import org.springframework.boot.EnvironmentPostProcessor
import org.springframework.boot.SpringApplication
import org.springframework.core.env.ConfigurableEnvironment
import org.springframework.core.env.MapPropertySource

/**
 * Enables OTLP trace export only when OTEL_EXPORTER_OTLP_ENDPOINT is explicitly configured.
 * Local/test runs without an endpoint keep OTLP exporters disabled so no traffic is sent to localhost:4318.
 */
class OtlpOptInEnvironmentPostProcessor : EnvironmentPostProcessor {

    override fun postProcessEnvironment(environment: ConfigurableEnvironment, application: SpringApplication) {
        val rawEndpoint = environment.getProperty(OTEL_ENDPOINT_ENV)
            ?: environment.getProperty(OTEL_ENDPOINT_PROP)
            ?: return
        val endpoint = rawEndpoint.trim()
        if (endpoint.isEmpty()) return

        val props = linkedMapOf<String, Any>()
        if (environment.getProperty(SPRING_OTLP_TRACING_ENDPOINT).isNullOrBlank()) {
            val normalized = if (endpoint.endsWith("/v1/traces")) {
                endpoint
            } else {
                "${endpoint.trimEnd('/')}/v1/traces"
            }
            props[SPRING_OTLP_TRACING_ENDPOINT] = normalized
        }
        val explicitFlag = environment.getProperty("OTEL_TRACING_EXPORT_ENABLED")
        if (explicitFlag.isNullOrBlank()) {
            props[SPRING_OTLP_TRACING_ENABLED] = "true"
        }
        if (props.isNotEmpty()) {
            environment.propertySources.addFirst(MapPropertySource(PROPERTY_SOURCE_NAME, props))
        }
    }

    companion object {
        const val PROPERTY_SOURCE_NAME = "deuktemsiruOtlpOptIn"
        const val OTEL_ENDPOINT_ENV = "OTEL_EXPORTER_OTLP_ENDPOINT"
        const val OTEL_ENDPOINT_PROP = "otel.exporter.otlp.endpoint"
        const val SPRING_OTLP_TRACING_ENDPOINT = "management.opentelemetry.tracing.export.otlp.endpoint"
        const val SPRING_OTLP_TRACING_ENABLED = "management.tracing.export.otlp.enabled"
    }
}

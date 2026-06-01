package com.deuktemsiru

import com.deuktemsiru.configuration.OtlpOptInEnvironmentPostProcessor
import com.deuktemsiru.configuration.TracePropagationFilter
import io.micrometer.core.instrument.MeterRegistry
import io.opentelemetry.sdk.trace.export.SpanExporter
import org.hamcrest.Matchers.matchesPattern
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.boot.SpringApplication
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.ApplicationContext
import org.springframework.core.env.Environment
import org.springframework.core.env.MapPropertySource
import org.springframework.core.env.StandardEnvironment
import org.springframework.core.task.AsyncTaskExecutor
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.util.concurrent.TimeUnit

@SpringBootTest(
    properties = [
        "spring.datasource.url=jdbc:h2:mem:observability;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.security.dev-endpoints-enabled=true",
        "management.tracing.sampling.probability=1.0",
    ],
)
@AutoConfigureMockMvc
class ObservabilityTest {

    @Autowired
    private lateinit var environment: Environment

    @Autowired
    private lateinit var applicationContext: ApplicationContext

    @Autowired
    @Qualifier("applicationTaskExecutor")
    private lateinit var taskExecutor: AsyncTaskExecutor

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Test
    fun `virtual threads are enabled and execute application tasks on virtual threads`() {
        assertEquals("true", environment.getProperty("spring.threads.virtual.enabled"))
        val ranOnVirtualThread = taskExecutor.submit<Boolean> { Thread.currentThread().isVirtual }
            .get(5, TimeUnit.SECONDS)
        assertTrue(ranOnVirtualThread, "Expected applicationTaskExecutor to run on a virtual thread")
    }

    @Test
    fun `OTLP exporters stay disabled by default when endpoint is not configured`() {
        val spanExporters = applicationContext.getBeansOfType(SpanExporter::class.java).values
        assertTrue(
            spanExporters.none { it.javaClass.name.contains("Otlp") },
            "Expected no OTLP SpanExporter beans when OTEL_EXPORTER_OTLP_ENDPOINT is unset, found: $spanExporters",
        )
        val meterRegistries = applicationContext.getBeansOfType(MeterRegistry::class.java).values
        assertTrue(
            meterRegistries.none { it.javaClass.name.contains("Otlp") },
            "Expected no OTLP MeterRegistry beans when OTEL_METRICS_EXPORT_ENABLED is false, found: $meterRegistries",
        )
    }

    @Test
    fun `OTLP opt-in post processor activates tracing, metrics, logs and headers only when endpoint is configured`() {
        val processor = OtlpOptInEnvironmentPostProcessor()
        val app = SpringApplication(DeuktemsiruApplication::class.java)

        val emptyEnv = StandardEnvironment()
        processor.postProcessEnvironment(emptyEnv, app)
        assertNull(emptyEnv.propertySources.get(OtlpOptInEnvironmentPostProcessor.PROPERTY_SOURCE_NAME))

        val blankEnv = StandardEnvironment().apply {
            propertySources.addFirst(
                MapPropertySource("test", mapOf(OtlpOptInEnvironmentPostProcessor.OTEL_ENDPOINT_ENV to "   ")),
            )
        }
        processor.postProcessEnvironment(blankEnv, app)
        assertNull(blankEnv.propertySources.get(OtlpOptInEnvironmentPostProcessor.PROPERTY_SOURCE_NAME))

        val configuredEnv = StandardEnvironment().apply {
            propertySources.addFirst(
                MapPropertySource(
                    "test",
                    mapOf(
                        OtlpOptInEnvironmentPostProcessor.OTEL_ENDPOINT_ENV to "http://openobserve:5080/api/default/",
                        OtlpOptInEnvironmentPostProcessor.OTEL_HEADERS_ENV to "Authorization=Basic%20YWJjK2RlZg==, X-Custom=val=1",
                        OtlpOptInEnvironmentPostProcessor.OTEL_METRICS_ENABLED_ENV to "true",
                        OtlpOptInEnvironmentPostProcessor.OTEL_LOGS_ENABLED_ENV to "true",
                    ),
                ),
            )
        }
        processor.postProcessEnvironment(configuredEnv, app)
        assertEquals(
            "http://openobserve:5080/api/default/v1/traces",
            configuredEnv.getProperty(OtlpOptInEnvironmentPostProcessor.SPRING_OTLP_TRACING_ENDPOINT),
        )
        assertEquals(
            "true",
            configuredEnv.getProperty(OtlpOptInEnvironmentPostProcessor.SPRING_OTLP_TRACING_ENABLED),
        )
        assertEquals(
            "http://openobserve:5080/api/default/v1/metrics",
            configuredEnv.getProperty(OtlpOptInEnvironmentPostProcessor.SPRING_OTLP_METRICS_URL),
        )
        assertEquals(
            "true",
            configuredEnv.getProperty(OtlpOptInEnvironmentPostProcessor.SPRING_OTLP_METRICS_ENABLED),
        )
        assertEquals(
            "http://openobserve:5080/api/default/v1/logs",
            configuredEnv.getProperty(OtlpOptInEnvironmentPostProcessor.SPRING_OTLP_LOGS_ENDPOINT),
        )
        assertEquals(
            "true",
            configuredEnv.getProperty(OtlpOptInEnvironmentPostProcessor.SPRING_OTLP_LOGS_ENABLED),
        )
        assertEquals(
            "Basic YWJjK2RlZg==",
            configuredEnv.getProperty("${OtlpOptInEnvironmentPostProcessor.SPRING_OTLP_TRACING_HEADERS}[Authorization]"),
        )
        assertEquals(
            "Basic YWJjK2RlZg==",
            configuredEnv.getProperty("${OtlpOptInEnvironmentPostProcessor.SPRING_OTLP_METRICS_HEADERS}[Authorization]"),
        )
        assertEquals(
            "Basic YWJjK2RlZg==",
            configuredEnv.getProperty("${OtlpOptInEnvironmentPostProcessor.SPRING_OTLP_LOGS_HEADERS}[Authorization]"),
        )
        assertEquals(
            "val=1",
            configuredEnv.getProperty("${OtlpOptInEnvironmentPostProcessor.SPRING_OTLP_TRACING_HEADERS}[X-Custom]"),
        )
    }

    @Test
    fun `incoming W3C traceparent propagates traceId across HTTP request handling`() {
        val incomingTraceId = "4bf92f3577b34da6a3ce929d0e0e4736"
        val incomingParentSpanId = "00f067aa0ba902b7"

        mockMvc.perform(
            get("/actuator/health")
                .header(TracePropagationFilter.TRACEPARENT_HEADER, "00-$incomingTraceId-$incomingParentSpanId-01"),
        )
            .andExpect(status().isOk)
            .andExpect(
                header().string(
                    TracePropagationFilter.TRACEPARENT_HEADER,
                    matchesPattern("^00-$incomingTraceId-[0-9a-f]{16}-01$"),
                ),
            )
    }
}

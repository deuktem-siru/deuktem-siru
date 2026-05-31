package com.deuktemsiru.configuration

import io.micrometer.tracing.Tracer
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.beans.factory.ObjectProvider
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

/**
 * Echoes the active W3C traceparent header on HTTP responses for end-to-end trace correlation.
 */
@Component
class TracePropagationFilter(
    private val tracerProvider: ObjectProvider<Tracer>,
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val current = tracerProvider.ifAvailable?.currentSpan()?.context()
        if (current != null && !response.containsHeader(TRACEPARENT_HEADER)) {
            val sampledFlag = if (current.sampled() == true) "01" else "00"
            response.setHeader(TRACEPARENT_HEADER, "00-${current.traceId()}-${current.spanId()}-$sampledFlag")
        }
        filterChain.doFilter(request, response)
    }

    companion object {
        const val TRACEPARENT_HEADER = "traceparent"
    }
}

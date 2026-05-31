package com.deuktemsiru.configuration

import com.deuktemsiru.modules.identity.api.Members
import com.deuktemsiru.modules.order.api.OrderQueries
import com.deuktemsiru.modules.store.api.Stores
import io.micrometer.core.instrument.Gauge
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.binder.MeterBinder
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class MetricsConfig {

    @Bean
    fun businessMetrics(
        orders: OrderQueries,
        stores: Stores,
        members: Members,
    ): MeterBinder = MeterBinder { registry: MeterRegistry ->
        fun gauge(name: String, description: String, count: () -> Long) {
            Gauge.builder(name) { count().toDouble() }
                .description(description)
                .register(registry)
        }

        gauge("deuktemsiru.orders.total", "Total orders") { orders.count() }
        gauge("deuktemsiru.stores.total", "Total stores") { stores.count() }
        gauge("deuktemsiru.members.total", "Total members") { members.count() }
    }
}

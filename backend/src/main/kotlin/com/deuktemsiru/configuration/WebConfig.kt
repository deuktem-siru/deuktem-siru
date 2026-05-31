package com.deuktemsiru.configuration

import com.deuktemsiru.modules.identity.adapter.out.security.CurrentMemberIdArgumentResolver
import java.nio.file.Files
import java.nio.file.Paths
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Configuration
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

@Configuration
class WebConfig(
    @Value("\${app.upload.menu-image-dir:uploads/menu-images}")
    private val menuImageDir: String,
    @Value("\${app.upload.s3.enabled:false}") private val s3Enabled: Boolean,
    private val currentMemberIdArgumentResolver: CurrentMemberIdArgumentResolver,
) : WebMvcConfigurer {

    override fun addResourceHandlers(registry: ResourceHandlerRegistry) {
        if (s3Enabled) return
        val path = Paths.get(menuImageDir).toAbsolutePath().normalize()
        Files.createDirectories(path)
        val location = path.toUri().toString().let {
            if (it.endsWith("/")) it else "$it/"
        }
        registry.addResourceHandler("/uploads/menu-images/**")
            .addResourceLocations(location)
    }

    override fun addArgumentResolvers(resolvers: MutableList<HandlerMethodArgumentResolver>) {
        resolvers.add(currentMemberIdArgumentResolver)
    }
}

package com.deuktemsiru.modules.identity.adapter.out.security

import com.deuktemsiru.modules.identity.adapter.out.persistence.MemberRepository
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class JwtAuthenticationFilter(
    private val jwtService: JwtService,
    private val members: MemberRepository,
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val token = request.getHeader("Authorization")
            ?.takeIf { it.startsWith("Bearer ") }
            ?.removePrefix("Bearer ")

        if (token != null && SecurityContextHolder.getContext().authentication == null) {
            jwtService.validate(token)?.takeIf {
                members.existsByMemberIdAndRoleAndStatusTrueAndDeletedAtIsNull(it.memberId, it.role)
            }?.let { user ->
                val authorities = listOf(SimpleGrantedAuthority("ROLE_${user.role.name}"))
                SecurityContextHolder.getContext().authentication =
                    UsernamePasswordAuthenticationToken(user, null, authorities)
            }
        }

        filterChain.doFilter(request, response)
    }
}

package com.deuktemsiru.modules.identity.api

data class JwtUser(
    val memberId: Long,
    val role: MemberRole,
)

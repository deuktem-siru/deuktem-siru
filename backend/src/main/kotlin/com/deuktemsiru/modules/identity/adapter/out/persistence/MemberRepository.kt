package com.deuktemsiru.modules.identity.adapter.out.persistence

import org.springframework.data.jpa.repository.JpaRepository
import com.deuktemsiru.modules.identity.api.MemberRole
import com.deuktemsiru.modules.identity.domain.Member
import jakarta.persistence.LockModeType
import java.util.Optional
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface MemberRepository : JpaRepository<Member, Long> {
    fun existsByMemberIdAndRoleAndStatusTrueAndDeletedAtIsNull(memberId: Long, role: MemberRole): Boolean
    fun findByEmail(email: String): Optional<Member>
    fun findByProviderAndProviderId(provider: com.deuktemsiru.modules.identity.domain.MemberProvider, providerId: String): Optional<Member>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Member m where m.memberId = :id")
    fun findByIdForUpdate(@Param("id") id: Long): Optional<Member>
}

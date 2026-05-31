package com.deuktemsiru.modules.identity.adapter.out.persistence

import org.springframework.data.jpa.repository.JpaRepository
import com.deuktemsiru.modules.identity.domain.Member
import com.deuktemsiru.modules.identity.domain.MemberStats
import java.util.Optional

interface MemberStatsRepository : JpaRepository<MemberStats, Long> {
    fun findByMember(member: Member): Optional<MemberStats>
}

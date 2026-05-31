package com.deuktemsiru.modules.store.adapter.out.persistence

import org.springframework.data.jpa.repository.JpaRepository
import com.deuktemsiru.modules.identity.domain.Member
import com.deuktemsiru.modules.store.domain.BusinessInfo
import java.util.Optional

interface BusinessInfoRepository : JpaRepository<BusinessInfo, Long> {
    fun findByMember(member: Member): Optional<BusinessInfo>
}

package com.deuktemsiru.modules.identity.api

import com.deuktemsiru.modules.identity.domain.Member

enum class MemberRole { CONSUMER, SELLER }

data class MemberLoggedOut(val member: Member)

interface Members {
    fun count(): Long
    fun findMember(memberId: Long): Member
    fun findMemberForUpdate(memberId: Long): Member
    fun debitSiru(memberId: Long, amount: Int)
    fun refundSiru(memberId: Long, amount: Int)
    fun recordPickup(memberId: Long, savedAmount: Int, quantity: Int)
}

package com.deuktemsiru.modules.settlement.adapter.inbound.web

import com.deuktemsiru.common.ApiResponse
import com.deuktemsiru.common.ok
import com.deuktemsiru.common.security.ADMIN_TOKEN_HEADER
import com.deuktemsiru.common.security.AdminAccess
import com.deuktemsiru.common.toEnumOrThrow
import com.deuktemsiru.modules.settlement.application.dto.SettlementItem
import com.deuktemsiru.modules.settlement.application.dto.SettlementStatusRequest
import com.deuktemsiru.modules.settlement.application.service.SettlementService
import com.deuktemsiru.modules.settlement.domain.SettlementStatus
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.*

/**
 * 운영자 전용 승인·정산 API. (PLAN P1 승인·정산)
 * JWT가 아니라 `X-Admin-Token` 헤더로 인증한다. `app.admin.token`(APP_ADMIN_TOKEN)이 비어 있으면 모두 401이다.
 */
@Tag(name = "Admin", description = "운영자 전용 승인·정산 API (X-Admin-Token 헤더 필요)")
@RestController
@RequestMapping("/api/v1/admin")
class SettlementAdminController(
    private val settlements: SettlementService,
    private val adminAccess: AdminAccess,
) {

    /** POST /api/v1/admin/settlements/{settlementId}/status — 정산 지급/반려 */
    @PostMapping("/settlements/{settlementId}/status")
    fun updateSettlementStatus(
        @RequestHeader(name = ADMIN_TOKEN_HEADER, required = false) token: String?,
        @PathVariable settlementId: Long,
        @RequestBody req: SettlementStatusRequest,
    ): ApiResponse<SettlementItem> {
        adminAccess.requireAdmin(token)
        val status = req.status.toEnumOrThrow<SettlementStatus>("정산 상태")
        return ok(
            settlements.updateSettlementStatus(settlementId, status),
            if (status == SettlementStatus.COMPLETED) "정산을 지급 완료 처리했습니다." else "정산을 반려했습니다.",
        )
    }

}

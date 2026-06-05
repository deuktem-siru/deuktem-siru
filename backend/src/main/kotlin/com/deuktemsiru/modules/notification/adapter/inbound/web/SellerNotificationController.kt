package com.deuktemsiru.modules.notification.adapter.inbound.web

import com.deuktemsiru.common.ApiResponse
import com.deuktemsiru.common.created
import com.deuktemsiru.common.ok
import com.deuktemsiru.modules.identity.api.CurrentMemberId
import com.deuktemsiru.modules.notification.application.dto.SellerNotificationResponse
import com.deuktemsiru.modules.notification.application.dto.SendNotificationRequest
import com.deuktemsiru.modules.notification.application.service.SellerNotificationService
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@Tag(name = "Seller Notifications", description = "판매자 고객 알림 발송 API")
@RestController
@RequestMapping("/api/v1/sellers/notifications")
class SellerNotificationController(
    private val service: SellerNotificationService,
) {

    /**
     * POST /api/v1/sellers/notifications
     * 찜한 소비자들에게 알림 발송
     */
    @PostMapping
    fun sendNotification(
        @CurrentMemberId sellerId: Long,
        @RequestBody req: SendNotificationRequest,
    ): ResponseEntity<ApiResponse<SellerNotificationResponse>> {
        return created(service.sendNotification(sellerId, req), "알림이 발송되었습니다.")
    }

    @GetMapping
    fun getNotifications(@CurrentMemberId sellerId: Long): ApiResponse<List<SellerNotificationResponse>> {
        return ok(service.getSellerNotifications(sellerId))
    }
}

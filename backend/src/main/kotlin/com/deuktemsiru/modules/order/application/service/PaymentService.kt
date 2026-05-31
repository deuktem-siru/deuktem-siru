package com.deuktemsiru.modules.order.application.service

import com.deuktemsiru.common.nowDateTime
import com.deuktemsiru.common.toEnumOrThrow
import com.deuktemsiru.modules.identity.api.Members
import com.deuktemsiru.modules.order.adapter.out.persistence.PaymentRepository
import com.deuktemsiru.modules.order.api.PaymentMethod
import com.deuktemsiru.modules.order.api.PaymentStatus
import com.deuktemsiru.modules.order.api.PaymentView
import com.deuktemsiru.modules.order.domain.Orders
import com.deuktemsiru.modules.order.domain.Payment
import java.time.Clock
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(propagation = Propagation.MANDATORY)
class PaymentService(
    private val paymentRepository: PaymentRepository,
    private val members: Members,
    private val clock: Clock,
) {
    fun charge(order: Orders, requestedMethod: String?): PaymentView {
        val method = (requestedMethod ?: "CASH").toEnumOrThrow<PaymentMethod>("결제 수단")

        if (method == PaymentMethod.SIRU) {
            members.debitSiru(order.consumer.memberId, order.totalPrice)
        }

        return paymentRepository.save(
            Payment(
                order = order,
                method = method,
                amount = order.totalPrice,
                status = PaymentStatus.COMPLETED,
                paidAt = now(),
                externalTransactionId = "${method.name}-${order.orderId}-${System.currentTimeMillis()}",
            )
        ).view()
    }

    fun refund(order: Orders) {
        val payment = latestPayment(order)
        if (payment != null && payment.status != PaymentStatus.REFUNDED) {
            if (payment.method == PaymentMethod.SIRU) {
                members.refundSiru(order.consumer.memberId, payment.amount)
            }
            paymentRepository.save(
                Payment(
                    order = order,
                    method = payment.method,
                    amount = payment.amount,
                    status = PaymentStatus.REFUNDED,
                    paidAt = now(),
                    externalTransactionId = "REFUND-${payment.paymentId}-${System.currentTimeMillis()}",
                )
            )
        }
    }

    fun latest(order: Orders) = latestPayment(order)?.view()

    fun latestByOrder(orderIds: List<Long>): Map<Long, PaymentView> {
        if (orderIds.isEmpty()) return emptyMap()
        return paymentRepository.findLatestByOrderIds(orderIds).associate { it.order.orderId to it.view() }
    }

    private fun latestPayment(order: Orders) =
        paymentRepository.findFirstByOrderOrderByPaymentIdDesc(order).orElse(null)

    private fun Payment.view() = PaymentView(method, status)

    private fun now() = clock.nowDateTime()
}

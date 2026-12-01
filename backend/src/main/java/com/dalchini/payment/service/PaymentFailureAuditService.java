package com.dalchini.payment.service;

import com.dalchini.payment.entity.PaymentStatus;
import com.dalchini.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persists payment failure audit state in an independent transaction so that
 * throwing BadRequestException in the caller does not roll back the FAILED audit record.
 */
@Service
@RequiredArgsConstructor
public class PaymentFailureAuditService {

    private final PaymentRepository paymentRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailedSignature(Long paymentId, String failureReason) {
        paymentRepository.findById(paymentId).ifPresent(p -> {
            p.setStatus(PaymentStatus.FAILED);
            p.setFailureReason(failureReason);
            paymentRepository.save(p);
        });
    }
}

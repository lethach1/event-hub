package com.eventhub.cashier.service.impl;

import com.eventhub.cashier.dto.CashierSearchQueryDTO;
import com.eventhub.cashier.dto.ConfirmPaymentDTO;
import com.eventhub.cashier.dto.ConfirmRefundDTO;
import com.eventhub.cashier.entity.Payout;
import com.eventhub.cashier.entity.Receipt;
import com.eventhub.cashier.repo.PayoutRepository;
import com.eventhub.cashier.repo.ReceiptRepository;
import com.eventhub.cashier.service.CashierService;
import com.eventhub.cashier.vo.CashierRegistrationVO;
import com.eventhub.cashier.vo.PaymentConfirmVO;
import com.eventhub.cashier.vo.PayoutVO;
import com.eventhub.cashier.vo.ReceiptVO;
import com.eventhub.cashier.vo.RefundConfirmVO;
import com.eventhub.common.api.PageResponse;
import com.eventhub.common.audit.AuditAction;
import com.eventhub.common.audit.AuditService;
import com.eventhub.common.code.VoucherCodeGenerator;
import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.util.MoneyUtils;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.notification.EmailService;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.registration.mapper.RegistrationMapper;
import com.eventhub.registration.repo.RegistrationRepository;
import com.eventhub.registration.service.RegistrationStateMachine;
import com.eventhub.registration.service.WaitlistPromotionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CashierServiceImpl implements CashierService {

    private final RegistrationRepository registrationRepository;
    private final ReceiptRepository receiptRepository;
    private final PayoutRepository payoutRepository;
    private final VoucherCodeGenerator voucherCodeGenerator;
    private final RegistrationStateMachine stateMachine;
    private final RegistrationMapper registrationMapper;
    private final WaitlistPromotionService waitlistPromotionService;
    private final AuditService auditService;
    private final EmailService emailService;
    private final Clock appClock;

    @Override
    public PageResponse<CashierRegistrationVO> listPendingPayments(CashierSearchQueryDTO query) {
        return search(RegistrationStatus.PENDING_PAYMENT, query);
    }

    @Override
    public PageResponse<CashierRegistrationVO> listPendingRefunds(CashierSearchQueryDTO query) {
        return search(RegistrationStatus.REFUND_PENDING, query);
    }

    @Override
    @Transactional
    public PaymentConfirmVO confirmPayment(String registrationCode, ConfirmPaymentDTO dto) {
        Registration registration = registrationRepository.findByCodeForUpdate(registrationCode)
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_18));

        if (registration.getStatus() != RegistrationStatus.PENDING_PAYMENT) {
            throw new BusinessException(MsgCode.MSG_19);
        }
        Instant now = Instant.now(appClock);
        if (registration.getHoldExpiresAt() != null && !now.isBefore(registration.getHoldExpiresAt())) {
            throw new BusinessException(MsgCode.MSG_21);
        }
        if (receiptRepository.existsByRegistrationId(registration.getId())) {
            throw new BusinessException(MsgCode.MSG_20);
        }

        stateMachine.assertTransition(RegistrationStatus.PENDING_PAYMENT, RegistrationStatus.CONFIRMED);

        Receipt receipt = new Receipt();
        receipt.setCode(voucherCodeGenerator.nextReceiptCode());
        receipt.setRegistration(registration);
        receipt.setAmount(registration.getAmountDue());
        receipt.setMethod(dto.getMethod());
        receipt.setTransactionRef(blankToNull(dto.getTransactionRef()));
        receipt.setNote(blankToNull(dto.getNote()));
        Receipt savedReceipt = receiptRepository.save(receipt);

        registration.setStatus(RegistrationStatus.CONFIRMED);
        registration.setHoldExpiresAt(null);
        registration.markActive();
        Registration savedReg = registrationRepository.save(registration);

        ReceiptVO receiptVO = toReceiptVO(savedReceipt);
        auditService.record(AuditAction.CONFIRM_PAYMENT, "RECEIPT", savedReceipt.getId(), null, receiptVO);

        String email = savedReg.getUser().getEmail();
        String code = savedReg.getCode();
        String title = savedReg.getEvent().getTitle();
        afterCommit(() -> emailService.sendPaymentConfirmed(email, code, title));

        return PaymentConfirmVO.builder()
                .registration(registrationMapper.toDetailVO(savedReg))
                .receipt(receiptVO)
                .build();
    }

    @Override
    @Transactional
    public RefundConfirmVO confirmRefund(String registrationCode, ConfirmRefundDTO dto) {
        Registration registration = registrationRepository.findByCodeForUpdate(registrationCode)
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_18));

        if (registration.getStatus() != RegistrationStatus.REFUND_PENDING) {
            throw new BusinessException(MsgCode.MSG_23);
        }
        if (payoutRepository.existsByRegistrationId(registration.getId())) {
            throw new BusinessException(MsgCode.MSG_20);
        }

        Receipt receipt = receiptRepository.findByRegistrationId(registration.getId())
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_24));

        long penalty = dto.getPenaltyAmount() == null ? 0L : dto.getPenaltyAmount();
        if (registration.getEvent().getStatus() == EventStatus.CANCELLED) {
            penalty = 0L;
        }
        if (penalty < 0 || penalty > receipt.getAmount()) {
            throw new BusinessException(MsgCode.MSG_22);
        }
        if (penalty > 0 && (dto.getPenaltyReason() == null || dto.getPenaltyReason().isBlank())) {
            throw new BusinessException(MsgCode.MSG_22);
        }

        stateMachine.assertTransition(RegistrationStatus.REFUND_PENDING, RegistrationStatus.REFUNDED);

        long refund = MoneyUtils.refundAmount(receipt.getAmount(), penalty);
        Payout payout = new Payout();
        payout.setCode(voucherCodeGenerator.nextPayoutCode());
        payout.setRegistration(registration);
        payout.setReceipt(receipt);
        payout.setAmountReceived(receipt.getAmount());
        payout.setPenaltyAmount(penalty);
        payout.setRefundAmount(refund);
        payout.setPenaltyReason(penalty > 0 ? dto.getPenaltyReason().trim() : null);
        payout.setMethod(dto.getMethod());
        payout.setTransactionRef(blankToNull(dto.getTransactionRef()));
        Payout savedPayout = payoutRepository.save(payout);

        registration.setStatus(RegistrationStatus.REFUNDED);
        registration.clearActiveSlot();
        registration.setHoldExpiresAt(null);
        Registration savedReg = registrationRepository.save(registration);

        waitlistPromotionService.promoteNextIfPossible(savedReg.getEvent().getId());

        PayoutVO payoutVO = toPayoutVO(savedPayout);
        auditService.record(AuditAction.CREATE_PAYOUT, "PAYOUT", savedPayout.getId(), null, payoutVO);

        String email = savedReg.getUser().getEmail();
        String code = savedReg.getCode();
        String title = savedReg.getEvent().getTitle();
        afterCommit(() -> emailService.sendRefundCompleted(email, code, title, refund));

        return RefundConfirmVO.builder()
                .registration(registrationMapper.toDetailVO(savedReg))
                .payout(payoutVO)
                .build();
    }

    private PageResponse<CashierRegistrationVO> search(RegistrationStatus status, CashierSearchQueryDTO query) {
        int size = query.getSize() > 0 ? Math.min(query.getSize(), 100) : 20;
        int page = Math.max(query.getPage(), 0);
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "registeredAt"));
        String q = query.getQ() == null ? null : query.getQ().trim();
        Page<Registration> result = registrationRepository.searchByStatus(status, q, pageable);
        return PageResponse.of(
                result.getContent().stream().map(this::toCashierVO).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements());
    }

    private CashierRegistrationVO toCashierVO(Registration r) {
        return CashierRegistrationVO.builder()
                .id(r.getId())
                .code(r.getCode())
                .status(r.getStatus())
                .amountDue(r.getAmountDue())
                .holdExpiresAt(r.getHoldExpiresAt())
                .registeredAt(r.getRegisteredAt())
                .attendeeName(r.getUser().getFullName())
                .attendeeEmail(r.getUser().getEmail())
                .attendeePhone(r.getUser().getPhone())
                .eventId(r.getEvent().getId())
                .eventTitle(r.getEvent().getTitle())
                .build();
    }

    private ReceiptVO toReceiptVO(Receipt receipt) {
        return ReceiptVO.builder()
                .id(receipt.getId())
                .code(receipt.getCode())
                .registrationCode(receipt.getRegistration().getCode())
                .amount(receipt.getAmount())
                .method(receipt.getMethod())
                .transactionRef(receipt.getTransactionRef())
                .note(receipt.getNote())
                .adjustmentNote(receipt.getAdjustmentNote())
                .createdAt(receipt.getCreatedAt())
                .build();
    }

    private PayoutVO toPayoutVO(Payout payout) {
        return PayoutVO.builder()
                .id(payout.getId())
                .code(payout.getCode())
                .registrationCode(payout.getRegistration().getCode())
                .receiptCode(payout.getReceipt().getCode())
                .amountReceived(payout.getAmountReceived())
                .penaltyAmount(payout.getPenaltyAmount())
                .refundAmount(payout.getRefundAmount())
                .penaltyReason(payout.getPenaltyReason())
                .method(payout.getMethod())
                .transactionRef(payout.getTransactionRef())
                .adjustmentNote(payout.getAdjustmentNote())
                .createdAt(payout.getCreatedAt())
                .build();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}

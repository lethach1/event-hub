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
import com.eventhub.common.exception.FieldValidationException;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.util.PageUtils;
import com.eventhub.notification.NotificationService;
import com.eventhub.user.entity.User;
import com.eventhub.user.repo.UserRepository;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.event.repo.EventRepository;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.registration.repo.RegistrationRepository;
import com.eventhub.registration.service.RegistrationStateMachine;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CashierServiceImpl implements CashierService {

    private static final Sort HOLD_EXPIRING_FIRST = Sort.by("holdExpiresAt", "id");
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "registeredAt", "id");

    private final RegistrationRepository registrationRepository;
    private final ReceiptRepository receiptRepository;
    private final PayoutRepository payoutRepository;
    private final VoucherCodeGenerator voucherCodeGenerator;
    private final RegistrationStateMachine stateMachine;
    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final Clock appClock;

    @Override
    public PageResponse<CashierRegistrationVO> searchRegistrations(CashierSearchQueryDTO query) {
        if (query.isAllStatuses()) {
            return search(EnumSet.allOf(RegistrationStatus.class), query, NEWEST_FIRST);
        }
        RegistrationStatus status = query.getStatus() == null
                ? RegistrationStatus.PENDING_PAYMENT : query.getStatus();
        return search(EnumSet.of(status), query,
                status == RegistrationStatus.PENDING_PAYMENT ? HOLD_EXPIRING_FIRST : NEWEST_FIRST);
    }

    @Override
    public PageResponse<CashierRegistrationVO> listPendingRefunds(CashierSearchQueryDTO query) {
        return search(EnumSet.of(RegistrationStatus.REFUND_PENDING), query, Sort.by("updatedAt", "id"));
    }

    @Override
    public CashierRegistrationVO getRegistration(String registrationCode) {
        return registrationRepository.findByCode(registrationCode)
                .map(r -> toCashierVOs(List.of(r)).get(0))
                .orElseThrow(() -> new NotFoundException(MsgCode.REGISTRATION_NOT_FOUND));
    }

    /** UC-13. */
    @Override
    @Transactional
    public PaymentConfirmVO confirmPayment(String registrationCode, ConfirmPaymentDTO dto) {
        Registration registration = lock(registrationCode);
        if (receiptRepository.existsByRegistrationId(registration.getId())) {
            throw new BusinessException(MsgCode.MSG_21);
        }
        if (registration.getStatus() == RegistrationStatus.EXPIRED || isHoldOver(registration)) {
            throw new BusinessException(MsgCode.MSG_20);
        }
        if (registration.getStatus() != RegistrationStatus.PENDING_PAYMENT) {
            throw new BusinessException(MsgCode.NOT_PENDING_PAYMENT);
        }

        Receipt receipt = new Receipt();
        receipt.setCode(voucherCodeGenerator.nextReceiptCode());
        receipt.setRegistration(registration);
        receipt.setAmount(registration.getAmountDue());
        receipt.setMethod(dto.getMethod());
        receipt.setTransactionRef(blankToNull(dto.getTransactionRef()));
        receipt.setNote(blankToNull(dto.getNote()));
        Receipt savedReceipt = receiptRepository.save(receipt);

        stateMachine.assertTransition(registration.getStatus(), RegistrationStatus.CONFIRMED);
        registration.setStatus(RegistrationStatus.CONFIRMED);
        registration.setHoldExpiresAt(null);
        registrationRepository.saveAndFlush(registration);

        ReceiptVO receiptVO = toReceiptVO(savedReceipt);
        auditService.record(AuditAction.CONFIRM_PAYMENT, "RECEIPT", savedReceipt.getId(), null, receiptVO);
        notificationService.paymentConfirmed(registration, savedReceipt);
        return PaymentConfirmVO.builder()
                .registration(toCashierVOs(List.of(registration)).get(0))
                .receipt(receiptVO)
                .build();
    }

    /** UC-14. Chỗ đã được nhả từ lúc chuyển RefundPending nên bước này không động đến danh sách chờ. */
    @Override
    @Transactional
    public RefundConfirmVO confirmRefund(String registrationCode, ConfirmRefundDTO dto) {
        Registration registration = lock(registrationCode);
        if (registration.getStatus() != RegistrationStatus.REFUND_PENDING) {
            throw new BusinessException(MsgCode.NOT_REFUND_PENDING);
        }
        Receipt receipt = receiptRepository.findByRegistrationId(registration.getId())
                .orElseThrow(() -> new NotFoundException(MsgCode.VOUCHER_NOT_FOUND));
        long penalty = validatedPenalty(registration, receipt, dto);

        Payout payout = new Payout();
        payout.setCode(voucherCodeGenerator.nextPayoutCode());
        payout.setRegistration(registration);
        payout.setReceipt(receipt);
        payout.setAmountReceived(receipt.getAmount());
        payout.setPenaltyAmount(penalty);
        payout.setRefundAmount(receipt.getAmount() - penalty);
        payout.setPenaltyReason(penalty > 0 ? dto.getPenaltyReason().trim() : null);
        payout.setMethod(dto.getMethod());
        payout.setTransactionRef(blankToNull(dto.getTransactionRef()));
        Payout savedPayout = payoutRepository.save(payout);

        stateMachine.assertTransition(registration.getStatus(), RegistrationStatus.REFUNDED);
        registration.setStatus(RegistrationStatus.REFUNDED);
        registration.clearActiveSlot();
        registrationRepository.saveAndFlush(registration);

        PayoutVO payoutVO = toPayoutVO(savedPayout);
        auditService.record(AuditAction.CREATE_PAYOUT, "PAYOUT", savedPayout.getId(), null, payoutVO);
        notificationService.refundCompleted(registration, savedPayout);
        return RefundConfirmVO.builder()
                .registration(toCashierVOs(List.of(registration)).get(0))
                .payout(payoutVO)
                .build();
    }

    private static long validatedPenalty(Registration registration, Receipt receipt, ConfirmRefundDTO dto) {
        long penalty = dto.getPenaltyAmount() == null ? 0L : dto.getPenaltyAmount();
        if (penalty != 0 && isPenaltyLocked(registration)) {
            throw new BusinessException(MsgCode.PENALTY_LOCKED);
        }
        if (penalty < 0 || penalty > receipt.getAmount()) {
            throw new BusinessException(MsgCode.MSG_22);
        }
        if (penalty > 0 && blankToNull(dto.getPenaltyReason()) == null) {
            throw new FieldValidationException("penaltyReason", "Nhập lý do khi có tiền phạt");
        }
        return penalty;
    }

    private static boolean isPenaltyLocked(Registration registration) {
        return registration.getEvent().getStatus() == EventStatus.CANCELLED;
    }

    private boolean isHoldOver(Registration registration) {
        return registration.getStatus() == RegistrationStatus.PENDING_PAYMENT
                && registration.getHoldExpiresAt() != null
                && !Instant.now(appClock).isBefore(registration.getHoldExpiresAt());
    }

    private Registration lock(String registrationCode) {
        registrationRepository.findEventIdByCode(registrationCode).ifPresent(eventRepository::findByIdForShare);
        return registrationRepository.findByCodeForUpdate(registrationCode)
                .orElseThrow(() -> new NotFoundException(MsgCode.REGISTRATION_NOT_FOUND));
    }

    private PageResponse<CashierRegistrationVO> search(Set<RegistrationStatus> statuses,
                                                       CashierSearchQueryDTO query, Sort sort) {
        Page<Registration> result = registrationRepository.search(statuses, query.getEventId(),
                PageUtils.containsPattern(query.getQ()),
                PageUtils.of(query.getPage(), query.getSize(), 20, sort));
        return PageResponse.of(toCashierVOs(result.getContent()),
                result.getNumber(), result.getSize(), result.getTotalElements());
    }

    private List<CashierRegistrationVO> toCashierVOs(List<Registration> registrations) {
        if (registrations.isEmpty()) {
            return List.of();
        }
        Map<Long, Receipt> receipts = receiptRepository
                .findByRegistrationIdIn(registrations.stream().map(Registration::getId).toList()).stream()
                .collect(Collectors.toMap(r -> r.getRegistration().getId(), Function.identity()));
        Set<Long> cancellerIds = registrations.stream().map(Registration::getCancelledBy)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> cancellers = userRepository.findAllById(cancellerIds).stream()
                .collect(Collectors.toMap(User::getId, User::getFullName));
        return registrations.stream()
                .map(r -> toCashierVO(r, receipts.get(r.getId()), cancellers)).toList();
    }

    private static CashierRegistrationVO toCashierVO(Registration r, Receipt receipt, Map<Long, String> cancellers) {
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
                .receiptCode(receipt == null ? null : receipt.getCode())
                .amountReceived(receipt == null ? null : receipt.getAmount())
                .cancelReason(r.getCancelReason())
                .cancelledByName(r.getCancelledBy() == null ? null : cancellers.get(r.getCancelledBy()))
                .cancelledByOrganizer(r.getCancelledBy() == null ? null
                        : !r.getCancelledBy().equals(r.getUser().getId()))
                .penaltyLocked(isPenaltyLocked(r))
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
}

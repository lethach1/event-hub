package com.eventhub.cashier.service.impl;

import com.eventhub.cashier.dto.AdjustmentNoteDTO;
import com.eventhub.cashier.dto.LedgerQueryDTO;
import com.eventhub.cashier.entity.Payout;
import com.eventhub.cashier.entity.Receipt;
import com.eventhub.cashier.repo.LedgerQueryRepository;
import com.eventhub.cashier.repo.LedgerQueryRepository.Entry;
import com.eventhub.cashier.repo.LedgerQueryRepository.VoucherType;
import com.eventhub.cashier.repo.PayoutRepository;
import com.eventhub.cashier.repo.ReceiptRepository;
import com.eventhub.cashier.service.LedgerService;
import com.eventhub.cashier.vo.LedgerEventVO;
import com.eventhub.cashier.vo.LedgerItemVO;
import com.eventhub.cashier.vo.LedgerSummaryVO;
import com.eventhub.common.api.PageResponse;
import com.eventhub.common.audit.AuditAction;
import com.eventhub.common.audit.AuditService;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.security.SecurityUtils;
import com.eventhub.common.util.PageUtils;
import com.eventhub.event.repo.EventRepository;
import com.eventhub.registration.entity.Registration;
import com.eventhub.user.entity.User;
import com.eventhub.user.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LedgerServiceImpl implements LedgerService {

    private final LedgerQueryRepository ledgerQueryRepository;
    private final ReceiptRepository receiptRepository;
    private final PayoutRepository payoutRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final Clock appClock;

    @Override
    public PageResponse<LedgerItemVO> list(LedgerQueryDTO query) {
        PageRequest page = PageUtils.of(query.getPage(), query.getSize(), 20, Sort.unsorted());
        VoucherType type = typeOf(query);
        List<Entry> entries = ledgerQueryRepository.findPage(type, query.getEventId(), query.getFrom(), query.getTo(),
                page.getPageNumber(), page.getPageSize());
        Map<Long, Receipt> receipts = byId(receiptRepository.findAllById(ids(entries, "PT")), Receipt::getId);
        Map<Long, Payout> payouts = byId(payoutRepository.findAllById(ids(entries, "PC")), Payout::getId);
        Map<Long, String> names = userNames(Stream.concat(
                receipts.values().stream().flatMap(r -> Stream.of(r.getCreatedBy(), r.getAdjustedBy())),
                payouts.values().stream().flatMap(p -> Stream.of(p.getCreatedBy(), p.getAdjustedBy()))));
        List<LedgerItemVO> items = entries.stream()
                .map(e -> "PT".equals(e.type())
                        ? fromReceipt(receipts.get(e.id()), names) : fromPayout(payouts.get(e.id()), names))
                .toList();
        return PageResponse.of(items, page.getPageNumber(), page.getPageSize(),
                ledgerQueryRepository.count(type, query.getEventId(), query.getFrom(), query.getTo()));
    }

    @Override
    public LedgerSummaryVO summary(LedgerQueryDTO query) {
        VoucherType type = typeOf(query);
        long receipts = type == VoucherType.PC ? 0
                : receiptRepository.sumAmount(query.getEventId(), query.getFrom(), query.getTo());
        long refunds = type == VoucherType.PT ? 0
                : payoutRepository.sumRefund(query.getEventId(), query.getFrom(), query.getTo());
        long penalties = type == VoucherType.PT ? 0
                : payoutRepository.sumPenalty(query.getEventId(), query.getFrom(), query.getTo());
        return LedgerSummaryVO.builder()
                .receiptTotal(receipts)
                .refundTotal(refunds)
                .penaltyTotal(penalties)
                .balance(receipts - refunds)
                .build();
    }

    @Override
    public List<LedgerEventVO> events() {
        return eventRepository.findPaidEventOptions();
    }

    @Override
    public LedgerItemVO getByVoucherCode(String voucherCode) {
        String code = normalize(voucherCode);
        return code.startsWith("PC-") ? toItem(payout(code)) : toItem(receipt(code));
    }

    /** BR-19: không sửa số tiền; chỉ Admin thêm ghi chú, lưu người, thời điểm và bản cũ trong audit_logs. */
    @Override
    @Transactional
    public LedgerItemVO updateAdjustmentNote(String voucherCode, AdjustmentNoteDTO dto) {
        String code = normalize(voucherCode);
        String note = dto.getAdjustmentNote().trim();
        Instant now = Instant.now(appClock);
        Long actor = SecurityUtils.requireCurrentUserId();
        if (code.startsWith("PC-")) {
            Payout payout = payout(code);
            auditNote("PAYOUT", payout.getId(), payout.getAdjustmentNote(), note);
            payout.setAdjustmentNote(note);
            payout.setAdjustedAt(now);
            payout.setAdjustedBy(actor);
            return toItem(payoutRepository.save(payout));
        }
        Receipt receipt = receipt(code);
        auditNote("RECEIPT", receipt.getId(), receipt.getAdjustmentNote(), note);
        receipt.setAdjustmentNote(note);
        receipt.setAdjustedAt(now);
        receipt.setAdjustedBy(actor);
        return toItem(receiptRepository.save(receipt));
    }

    private void auditNote(String type, Long id, String before, String after) {
        auditService.record(AuditAction.ADJUST_VOUCHER, type, id,
                Collections.singletonMap("adjustmentNote", before), Map.of("adjustmentNote", after));
    }

    private Receipt receipt(String code) {
        return receiptRepository.findByCode(code)
                .orElseThrow(() -> new NotFoundException(MsgCode.VOUCHER_NOT_FOUND));
    }

    private Payout payout(String code) {
        return payoutRepository.findByCode(code)
                .orElseThrow(() -> new NotFoundException(MsgCode.VOUCHER_NOT_FOUND));
    }

    private LedgerItemVO toItem(Receipt r) {
        return fromReceipt(r, userNames(Stream.of(r.getCreatedBy(), r.getAdjustedBy())));
    }

    private LedgerItemVO toItem(Payout p) {
        return fromPayout(p, userNames(Stream.of(p.getCreatedBy(), p.getAdjustedBy())));
    }

    private static LedgerItemVO fromReceipt(Receipt r, Map<Long, String> names) {
        return common("PT", r.getCode(), r.getRegistration())
                .amount(r.getAmount())
                .method(r.getMethod())
                .transactionRef(r.getTransactionRef())
                .note(r.getNote())
                .adjustmentNote(r.getAdjustmentNote())
                .adjustedByName(name(names, r.getAdjustedBy()))
                .adjustedAt(r.getAdjustedAt())
                .createdByName(name(names, r.getCreatedBy()))
                .createdAt(r.getCreatedAt())
                .build();
    }

    private static LedgerItemVO fromPayout(Payout p, Map<Long, String> names) {
        return common("PC", p.getCode(), p.getRegistration())
                .amount(p.getAmountReceived())
                .penaltyAmount(p.getPenaltyAmount())
                .refundAmount(p.getRefundAmount())
                .penaltyReason(p.getPenaltyReason())
                .receiptCode(p.getReceipt().getCode())
                .method(p.getMethod())
                .transactionRef(p.getTransactionRef())
                .adjustmentNote(p.getAdjustmentNote())
                .adjustedByName(name(names, p.getAdjustedBy()))
                .adjustedAt(p.getAdjustedAt())
                .createdByName(name(names, p.getCreatedBy()))
                .createdAt(p.getCreatedAt())
                .build();
    }

    private static LedgerItemVO.LedgerItemVOBuilder common(String type, String code, Registration reg) {
        return LedgerItemVO.builder()
                .voucherType(type)
                .voucherCode(code)
                .registrationCode(reg.getCode())
                .eventId(reg.getEvent().getId())
                .eventTitle(reg.getEvent().getTitle())
                .attendeeName(reg.getUser().getFullName())
                .attendeeEmail(reg.getUser().getEmail());
    }

    private Map<Long, String> userNames(Stream<Long> ids) {
        return userRepository.findAllById(ids.filter(Objects::nonNull).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(User::getId, User::getFullName));
    }

    private static String name(Map<Long, String> names, Long id) {
        return id == null ? null : names.get(id);
    }

    private static VoucherType typeOf(LedgerQueryDTO query) {
        return query.getType() == null ? VoucherType.ALL : query.getType();
    }

    private static List<Long> ids(List<Entry> entries, String type) {
        return entries.stream().filter(e -> type.equals(e.type())).map(Entry::id).toList();
    }

    private static <T> Map<Long, T> byId(List<T> items, Function<T, Long> id) {
        return items.stream().collect(Collectors.toMap(id, Function.identity()));
    }

    private static String normalize(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }
}

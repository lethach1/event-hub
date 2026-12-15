package com.eventhub.cashier.service.impl;

import com.eventhub.cashier.dto.AdjustmentNoteDTO;
import com.eventhub.cashier.dto.LedgerQueryDTO;
import com.eventhub.cashier.entity.Payout;
import com.eventhub.cashier.entity.Receipt;
import com.eventhub.cashier.repo.PayoutRepository;
import com.eventhub.cashier.repo.ReceiptRepository;
import com.eventhub.cashier.service.LedgerService;
import com.eventhub.cashier.vo.LedgerItemVO;
import com.eventhub.common.api.PageResponse;
import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LedgerServiceImpl implements LedgerService {

    private final ReceiptRepository receiptRepository;
    private final PayoutRepository payoutRepository;
    private final Clock appClock;

    @Override
    public PageResponse<LedgerItemVO> list(LedgerQueryDTO query) {
        String type = query.getType() == null ? "ALL" : query.getType().trim().toUpperCase();
        int size = query.getSize() > 0 ? Math.min(query.getSize(), 100) : 20;
        int page = Math.max(query.getPage(), 0);
        PageRequest pageable = PageRequest.of(0, 500, Sort.by(Sort.Direction.DESC, "createdAt"));

        List<LedgerItemVO> items = new ArrayList<>();
        if ("ALL".equals(type) || "PT".equals(type)) {
            Page<Receipt> receipts = receiptRepository.findLedger(query.getFrom(), query.getTo(), pageable);
            receipts.forEach(r -> items.add(fromReceipt(r)));
        }
        if ("ALL".equals(type) || "PC".equals(type)) {
            Page<Payout> payouts = payoutRepository.findLedger(query.getFrom(), query.getTo(), pageable);
            payouts.forEach(p -> items.add(fromPayout(p)));
        }

        items.sort(Comparator.comparing(LedgerItemVO::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())));
        int fromIdx = Math.min(page * size, items.size());
        int toIdx = Math.min(fromIdx + size, items.size());
        return PageResponse.of(items.subList(fromIdx, toIdx), page, size, items.size());
    }

    @Override
    public LedgerItemVO getByVoucherCode(String voucherCode) {
        return resolve(voucherCode.trim().toUpperCase());
    }

    @Override
    @Transactional
    public LedgerItemVO updateAdjustmentNote(String voucherCode, AdjustmentNoteDTO dto) {
        String code = voucherCode.trim().toUpperCase();
        Instant now = Instant.now(appClock);
        Long actor = SecurityUtils.currentUserId().orElse(null);

        if (code.startsWith("PT-")) {
            Receipt receipt = receiptRepository.findByCode(code)
                    .orElseThrow(() -> new NotFoundException(MsgCode.MSG_24));
            receipt.setAdjustmentNote(dto.getAdjustmentNote().trim());
            receipt.setAdjustedAt(now);
            receipt.setAdjustedBy(actor);
            return fromReceipt(receiptRepository.save(receipt));
        }
        if (code.startsWith("PC-")) {
            Payout payout = payoutRepository.findByCode(code)
                    .orElseThrow(() -> new NotFoundException(MsgCode.MSG_24));
            payout.setAdjustmentNote(dto.getAdjustmentNote().trim());
            payout.setAdjustedAt(now);
            payout.setAdjustedBy(actor);
            return fromPayout(payoutRepository.save(payout));
        }
        throw new BusinessException(MsgCode.MSG_24);
    }

    private LedgerItemVO resolve(String code) {
        if (code.startsWith("PT-")) {
            return receiptRepository.findByCode(code)
                    .map(this::fromReceipt)
                    .orElseThrow(() -> new NotFoundException(MsgCode.MSG_24));
        }
        if (code.startsWith("PC-")) {
            return payoutRepository.findByCode(code)
                    .map(this::fromPayout)
                    .orElseThrow(() -> new NotFoundException(MsgCode.MSG_24));
        }
        throw new NotFoundException(MsgCode.MSG_24);
    }

    private LedgerItemVO fromReceipt(Receipt r) {
        return LedgerItemVO.builder()
                .voucherType("PT")
                .voucherCode(r.getCode())
                .registrationCode(r.getRegistration().getCode())
                .amount(r.getAmount())
                .method(r.getMethod())
                .adjustmentNote(r.getAdjustmentNote())
                .createdAt(r.getCreatedAt())
                .build();
    }

    private LedgerItemVO fromPayout(Payout p) {
        return LedgerItemVO.builder()
                .voucherType("PC")
                .voucherCode(p.getCode())
                .registrationCode(p.getRegistration().getCode())
                .amount(p.getAmountReceived())
                .penaltyAmount(p.getPenaltyAmount())
                .refundAmount(p.getRefundAmount())
                .method(p.getMethod())
                .adjustmentNote(p.getAdjustmentNote())
                .createdAt(p.getCreatedAt())
                .build();
    }
}

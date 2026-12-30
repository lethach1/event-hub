package com.eventhub.cashier.controller;

import com.eventhub.cashier.dto.AdjustmentNoteDTO;
import com.eventhub.cashier.dto.LedgerQueryDTO;
import com.eventhub.cashier.service.LedgerService;
import com.eventhub.cashier.vo.LedgerEventVO;
import com.eventhub.cashier.vo.LedgerItemVO;
import com.eventhub.cashier.vo.LedgerSummaryVO;
import com.eventhub.common.api.ApiResponse;
import com.eventhub.common.api.PageResponse;
import com.eventhub.common.msg.MsgCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Ledger")
@RestController
@RequestMapping("/api/v1/ledger")
@RequiredArgsConstructor
public class LedgerController {

    private final LedgerService ledgerService;

    @Operation(summary = "Sổ thu chi (PT/PC)")
    @GetMapping
    @PreAuthorize("hasAnyRole('CASHIER','ADMIN')")
    public ApiResponse<PageResponse<LedgerItemVO>> list(LedgerQueryDTO query) {
        return ApiResponse.ok(ledgerService.list(query));
    }

    @Operation(summary = "Tổng thu, tổng hoàn, tiền phạt, số dư theo bộ lọc")
    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('CASHIER','ADMIN')")
    public ApiResponse<LedgerSummaryVO> summary(LedgerQueryDTO query) {
        return ApiResponse.ok(ledgerService.summary(query));
    }

    @Operation(summary = "Các sự kiện có phí để chọn trong bộ lọc")
    @GetMapping("/events")
    @PreAuthorize("hasAnyRole('CASHIER','ADMIN')")
    public ApiResponse<List<LedgerEventVO>> events() {
        return ApiResponse.ok(ledgerService.events());
    }

    @Operation(summary = "Chi tiết phiếu theo mã PT/PC")
    @GetMapping("/{voucherCode}")
    @PreAuthorize("hasAnyRole('CASHIER','ADMIN')")
    public ApiResponse<LedgerItemVO> detail(@PathVariable String voucherCode) {
        return ApiResponse.ok(ledgerService.getByVoucherCode(voucherCode));
    }

    @Operation(summary = "Bổ sung ghi chú điều chỉnh (Admin, BR-19)")
    @PatchMapping("/{voucherCode}/adjustment-note")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LedgerItemVO> adjustmentNote(@PathVariable String voucherCode,
                                                    @Valid @RequestBody AdjustmentNoteDTO dto) {
        return ApiResponse.ok(ledgerService.updateAdjustmentNote(voucherCode, dto), MsgCode.MSG_07);
    }
}

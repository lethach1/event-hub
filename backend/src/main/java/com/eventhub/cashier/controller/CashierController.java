package com.eventhub.cashier.controller;

import com.eventhub.cashier.dto.CashierSearchQueryDTO;
import com.eventhub.cashier.dto.ConfirmPaymentDTO;
import com.eventhub.cashier.dto.ConfirmRefundDTO;
import com.eventhub.cashier.service.CashierService;
import com.eventhub.cashier.vo.CashierRegistrationVO;
import com.eventhub.cashier.vo.PaymentConfirmVO;
import com.eventhub.cashier.vo.RefundConfirmVO;
import com.eventhub.common.api.ApiResponse;
import com.eventhub.common.api.PageResponse;
import com.eventhub.common.msg.MsgCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Cashier")
@RestController
@RequestMapping("/api/v1/cashier")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CASHIER')")
public class CashierController {

    private final CashierService cashierService;

    @Operation(summary = "Tra cứu lượt đăng ký (mặc định lọc chờ thanh toán)")
    @GetMapping("/registrations")
    public ApiResponse<PageResponse<CashierRegistrationVO>> searchRegistrations(CashierSearchQueryDTO query) {
        return ApiResponse.ok(cashierService.searchRegistrations(query));
    }

    @Operation(summary = "Chi tiết một lượt đăng ký để thu hoặc hoàn tiền")
    @GetMapping("/registrations/{code}")
    public ApiResponse<CashierRegistrationVO> getRegistration(@PathVariable String code) {
        return ApiResponse.ok(cashierService.getRegistration(code));
    }

    @Operation(summary = "Xác nhận thu tiền và lập phiếu thu")
    @PostMapping("/registrations/{code}/confirm-payment")
    public ApiResponse<PaymentConfirmVO> confirmPayment(@PathVariable String code,
                                                        @Valid @RequestBody ConfirmPaymentDTO dto) {
        PaymentConfirmVO vo = cashierService.confirmPayment(code, dto);
        return ApiResponse.ok(vo, MsgCode.MSG_23, vo.getReceipt().getCode());
    }

    @Operation(summary = "Danh sách chờ hoàn tiền")
    @GetMapping("/refunds")
    public ApiResponse<PageResponse<CashierRegistrationVO>> pendingRefunds(CashierSearchQueryDTO query) {
        return ApiResponse.ok(cashierService.listPendingRefunds(query));
    }

    @Operation(summary = "Xác nhận hoàn tiền và lập phiếu chi")
    @PostMapping("/registrations/{code}/confirm-refund")
    public ApiResponse<RefundConfirmVO> confirmRefund(@PathVariable String code,
                                                      @Valid @RequestBody ConfirmRefundDTO dto) {
        RefundConfirmVO vo = cashierService.confirmRefund(code, dto);
        return ApiResponse.ok(vo, MsgCode.MSG_24, vo.getPayout().getCode());
    }
}

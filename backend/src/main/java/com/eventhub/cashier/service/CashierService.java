package com.eventhub.cashier.service;

import com.eventhub.cashier.dto.CashierSearchQueryDTO;
import com.eventhub.cashier.dto.ConfirmPaymentDTO;
import com.eventhub.cashier.dto.ConfirmRefundDTO;
import com.eventhub.cashier.vo.CashierRegistrationVO;
import com.eventhub.cashier.vo.PaymentConfirmVO;
import com.eventhub.cashier.vo.RefundConfirmVO;
import com.eventhub.common.api.PageResponse;

public interface CashierService {

    PageResponse<CashierRegistrationVO> searchRegistrations(CashierSearchQueryDTO query);

    CashierRegistrationVO getRegistration(String registrationCode);

    PaymentConfirmVO confirmPayment(String registrationCode, ConfirmPaymentDTO dto);

    PageResponse<CashierRegistrationVO> listPendingRefunds(CashierSearchQueryDTO query);

    RefundConfirmVO confirmRefund(String registrationCode, ConfirmRefundDTO dto);
}

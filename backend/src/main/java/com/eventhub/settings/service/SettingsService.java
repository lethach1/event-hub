package com.eventhub.settings.service;

import com.eventhub.settings.vo.OrganizationVO;
import com.eventhub.settings.vo.PaymentInfoVO;

public interface SettingsService {

    PaymentInfoVO paymentInfo();

    /** Phần công khai, không kèm tài khoản ngân hàng. */
    OrganizationVO organization();
}

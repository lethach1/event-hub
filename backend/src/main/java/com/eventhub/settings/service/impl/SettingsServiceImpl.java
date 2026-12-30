package com.eventhub.settings.service.impl;

import com.eventhub.settings.entity.SystemSetting;
import com.eventhub.settings.repo.SystemSettingRepository;
import com.eventhub.settings.service.SettingsService;
import com.eventhub.settings.vo.OrganizationVO;
import com.eventhub.settings.vo.PaymentInfoVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SettingsServiceImpl implements SettingsService {

    private final SystemSettingRepository systemSettingRepository;

    @Override
    public PaymentInfoVO paymentInfo() {
        List<String> keys = List.of(
                "org.name", "org.address", "payment.bank_name",
                "payment.account_no", "payment.account_name", "payment.transfer_note_template");
        Map<String, String> map = values(keys);
        return PaymentInfoVO.builder()
                .orgName(map.getOrDefault("org.name", ""))
                .orgAddress(map.getOrDefault("org.address", ""))
                .bankName(map.getOrDefault("payment.bank_name", ""))
                .accountNo(map.getOrDefault("payment.account_no", ""))
                .accountName(map.getOrDefault("payment.account_name", ""))
                .transferNoteTemplate(map.getOrDefault("payment.transfer_note_template", "Nội dung CK: {code}"))
                .build();
    }

    @Override
    public OrganizationVO organization() {
        Map<String, String> map = values(List.of("org.name", "org.address"));
        return new OrganizationVO(map.getOrDefault("org.name", ""), map.getOrDefault("org.address", ""));
    }

    private Map<String, String> values(List<String> keys) {
        return systemSettingRepository.findBySettingKeyIn(keys).stream()
                .collect(Collectors.toMap(SystemSetting::getSettingKey, SystemSetting::getSettingValue, (a, b) -> a));
    }
}

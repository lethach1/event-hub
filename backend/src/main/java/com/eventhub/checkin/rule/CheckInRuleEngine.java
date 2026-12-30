package com.eventhub.checkin.rule;

import com.eventhub.checkin.vo.ScanResultVO;
import com.eventhub.common.exception.BusinessException;
import com.eventhub.registration.entity.Registration;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class CheckInRuleEngine {

    private final List<CheckInRule> rules;

    public void evaluate(CheckInContext context) {
        for (CheckInRule rule : rules) {
            rule.evaluate(context).ifPresent(failure -> {
                throw BusinessException.withData(ticketOf(context.getRegistration()), failure.code(), failure.args());
            });
        }
    }

    /** UC-16 bước 6: kết quả kèm họ tên khách, kể cả khi vé bị từ chối. */
    private static ScanResultVO ticketOf(Registration registration) {
        return registration == null ? null : ScanResultVO.builder()
                .code(registration.getCode())
                .attendeeName(registration.getUser().getFullName())
                .status(registration.getStatus())
                .checkedInAt(registration.getCheckedInAt())
                .build();
    }
}

package com.eventhub.checkin.rule;

import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.msg.MsgCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class CheckInRuleEngine {

    private final List<CheckInRule> rules;

    public void evaluate(CheckInContext context) {
        for (CheckInRule rule : rules) {
            Optional<MsgCode> failure = rule.evaluate(context);
            if (failure.isPresent()) {
                throw new BusinessException(failure.get());
            }
        }
    }
}

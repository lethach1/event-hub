package com.eventhub.common.code;

import com.eventhub.cashier.entity.CounterKind;
import com.eventhub.cashier.repo.DailyCounterRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

@Component
public class VoucherCodeGenerator extends AbstractCodeGenerator {

    private final DailyCounterRepository dailyCounterRepository;

    public VoucherCodeGenerator(Clock clock, DailyCounterRepository dailyCounterRepository) {
        super(clock);
        this.dailyCounterRepository = dailyCounterRepository;
    }

    @Transactional
    public String nextReceiptCode() {
        return nextCode(CounterKind.PT, "PT");
    }

    @Transactional
    public String nextPayoutCode() {
        return nextCode(CounterKind.PC, "PC");
    }

    private String nextCode(CounterKind kind, String prefix) {
        LocalDate day = today();
        dailyCounterRepository.increment(kind.name(), day);
        int next = dailyCounterRepository.currentValue(kind.name(), day);
        return prefix + "-" + day.format(YYYYMMDD) + "-" + String.format("%04d", next);
    }
}

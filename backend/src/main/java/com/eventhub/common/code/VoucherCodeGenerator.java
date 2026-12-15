package com.eventhub.common.code;

import com.eventhub.cashier.entity.CounterKind;
import com.eventhub.cashier.entity.DailyCounter;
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
        DailyCounter counter = dailyCounterRepository.findForUpdate(kind, day)
                .orElseGet(() -> {
                    DailyCounter created = new DailyCounter();
                    created.setKind(kind);
                    created.setDay(day);
                    created.setLastValue(0);
                    return dailyCounterRepository.saveAndFlush(created);
                });
        // re-lock if just inserted without lock
        counter = dailyCounterRepository.findForUpdate(kind, day).orElse(counter);
        int next = counter.getLastValue() + 1;
        counter.setLastValue(next);
        dailyCounterRepository.save(counter);
        return prefix + "-" + day.format(YYYYMMDD) + "-" + String.format("%04d", next);
    }
}

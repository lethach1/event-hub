package com.eventhub.common.code;

import com.eventhub.cashier.entity.CounterKind;
import com.eventhub.cashier.entity.DailyCounter;
import com.eventhub.cashier.repo.DailyCounterRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VoucherCodeGeneratorTest {

    @Mock
    private DailyCounterRepository dailyCounterRepository;

    @Test
    void nextReceiptCodeIncrementsSequence() {
        ZoneId zone = ZoneId.of("Asia/Ho_Chi_Minh");
        Clock clock = Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), zone);
        LocalDate day = LocalDate.of(2026, 12, 15);

        DailyCounter counter = new DailyCounter();
        counter.setKind(CounterKind.PT);
        counter.setDay(day);
        counter.setLastValue(2);

        when(dailyCounterRepository.findForUpdate(CounterKind.PT, day)).thenReturn(Optional.of(counter));
        when(dailyCounterRepository.save(ArgumentMatchers.any(DailyCounter.class))).thenAnswer(inv -> inv.getArgument(0));

        VoucherCodeGenerator generator = new VoucherCodeGenerator(clock, dailyCounterRepository);
        String code = generator.nextReceiptCode();
        assertEquals("PT-20261215-0003", code);
        assertEquals(3, counter.getLastValue());
        assertTrue(code.startsWith("PT-"));
    }
}

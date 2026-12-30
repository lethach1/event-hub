package com.eventhub.common.code;

import com.eventhub.cashier.repo.DailyCounterRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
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

        when(dailyCounterRepository.currentValue("PT", day)).thenReturn(3);

        VoucherCodeGenerator generator = new VoucherCodeGenerator(clock, dailyCounterRepository);
        String code = generator.nextReceiptCode();
        assertEquals("PT-20261215-0003", code);
        verify(dailyCounterRepository).increment("PT", day);
    }
}

package com.eventhub.cashier.dto;

import com.eventhub.cashier.repo.LedgerQueryRepository.VoucherType;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.Instant;

@Getter
@Setter
public class LedgerQueryDTO {

    private VoucherType type = VoucherType.ALL;

    private Long eventId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private Instant from;

    /** Không bao gồm thời điểm này. */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private Instant to;

    private int page = 0;
    private int size = 20;
}

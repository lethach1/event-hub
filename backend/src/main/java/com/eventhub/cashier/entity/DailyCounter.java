package com.eventhub.cashier.entity;

import com.eventhub.common.persistence.AbstractAuditEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "daily_counters")
@IdClass(DailyCounterId.class)
public class DailyCounter extends AbstractAuditEntity {

    @Id
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 2)
    private CounterKind kind;

    @Id
    @Column(nullable = false)
    private LocalDate day;

    @Column(name = "`last_value`", nullable = false)
    private Integer lastValue = 0;
}

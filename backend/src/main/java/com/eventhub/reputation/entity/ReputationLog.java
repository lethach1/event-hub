package com.eventhub.reputation.entity;

import com.eventhub.common.persistence.AbstractAuditEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "reputation_logs")
public class ReputationLog extends AbstractAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "registration_id")
    private Long registrationId;

    @Column(name = "point_change", nullable = false)
    private Integer pointChange;

    @Column(nullable = false, length = 255)
    private String reason;
}

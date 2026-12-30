package com.eventhub.event.entity;

import com.eventhub.category.entity.Category;
import com.eventhub.common.persistence.AbstractAuditEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "events")
public class Event extends AbstractAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "cover_image", length = 255)
    private String coverImage;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EventFormat format = EventFormat.OFFLINE;

    @Column(length = 255)
    private String location;

    @Column(name = "online_link", length = 255)
    private String onlineLink;

    /** Chỉ bản nháp vừa nhân bản mới được để trống thời gian (UC-18). */
    @Column(name = "start_at")
    private Instant startAt;

    @Column(name = "end_at")
    private Instant endAt;

    @Column(name = "register_open_at")
    private Instant registerOpenAt;

    @Column(name = "register_close_at")
    private Instant registerCloseAt;

    @Column(name = "ticket_price", nullable = false)
    private Long ticketPrice = 0L;

    @Column(nullable = false)
    private Integer capacity;

    @Column(name = "hold_hours", nullable = false)
    private Integer holdHours = 48;

    @Column(name = "waitlist_enabled", nullable = false)
    private Boolean waitlistEnabled = true;

    @Column(name = "reminder_enabled", nullable = false)
    private Boolean reminderEnabled = true;

    @Column(name = "reminder_hours_1", nullable = false)
    private Integer reminderHours1 = 24;

    @Column(name = "reminder_hours_2")
    private Integer reminderHours2;

    @Column(name = "self_cancel_enabled", nullable = false)
    private Boolean selfCancelEnabled = true;

    @Column(name = "self_cancel_before_hours", nullable = false)
    private Integer selfCancelBeforeHours = 0;

    @Column(name = "checkin_open_minutes", nullable = false)
    private Integer checkinOpenMinutes = 60;

    @Column(name = "feedback_enabled", nullable = false)
    private Boolean feedbackEnabled = true;

    @Column(name = "noshow_penalty_enabled", nullable = false)
    private Boolean noshowPenaltyEnabled = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EventStatus status = EventStatus.DRAFT;

    /** Sự kiện kết thúc khi đang ẩn: COMPLETED nhưng vẫn chỉ Admin xem được. */
    @Column(nullable = false)
    private Boolean unlisted = false;

    @Column(name = "cancel_reason", length = 255)
    private String cancelReason;
}

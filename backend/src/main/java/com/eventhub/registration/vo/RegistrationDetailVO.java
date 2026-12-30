package com.eventhub.registration.vo;

import com.eventhub.event.entity.EventFormat;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.registration.entity.RegistrationStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class RegistrationDetailVO {

    private Long id;
    private String code;
    /** Chỉ có khi trạng thái là CONFIRMED (UC-09). */
    private String qrToken;
    private Long eventId;
    private String eventTitle;
    private EventStatus eventStatus;
    /** false khi sự kiện đang ẩn hoặc đã kết thúc lúc đang ẩn: trang sự kiện chỉ Admin mở được. */
    private boolean eventPageVisible;
    private EventFormat eventFormat;
    private Instant eventStartAt;
    private Instant eventEndAt;
    private String eventLocation;
    private String eventOnlineLink;
    private Long ticketPrice;
    private RegistrationStatus status;
    private Long amountDue;
    private Instant holdExpiresAt;
    private Instant registeredAt;
    private Instant checkedInAt;
    private String cancelReason;
    /** true nếu do ban tổ chức hủy, false nếu người tham gia tự hủy, null nếu chưa hủy. */
    private Boolean cancelledByOrganizer;
    /** Thời điểm đổi trạng thái gần nhất, dùng cho NoShow / Cancelled / Expired. */
    private Instant updatedAt;
    private Instant createdAt;

    private Long waitlistPosition;
    private boolean canCancel;
    private Instant cancelDeadline;

    private String receiptCode;
    private Long amountReceived;
    private String payoutCode;
    private Long penaltyAmount;
    private String penaltyReason;
    private Long refundAmount;

    private boolean canFeedback;
    private Integer feedbackRating;
    private String feedbackComment;
}

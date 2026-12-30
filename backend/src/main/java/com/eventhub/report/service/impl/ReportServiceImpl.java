package com.eventhub.report.service.impl;

import com.eventhub.cashier.repo.PayoutRepository;
import com.eventhub.cashier.repo.ReceiptRepository;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.util.TimeUtils;
import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.event.mapper.EventMapper;
import com.eventhub.event.repo.EventRepository;
import com.eventhub.feedback.repo.FeedbackRepository;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.registration.repo.RegistrationRepository;
import com.eventhub.registration.service.EventRegistrationQueryService;
import com.eventhub.report.service.ExcelWriter;
import com.eventhub.report.service.ReportService;
import com.eventhub.report.service.StatusLabels;
import com.eventhub.report.vo.DashboardVO;
import com.eventhub.report.vo.EventReportVO;
import com.eventhub.user.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private static final int UPCOMING_SIZE = 5;
    private static final Set<EventStatus> PUBLIC_STATUSES =
            EnumSet.of(EventStatus.PUBLISHED, EventStatus.ONGOING, EventStatus.COMPLETED);
    private static final Set<RegistrationStatus> VALID_TICKETS =
            EnumSet.of(RegistrationStatus.CONFIRMED, RegistrationStatus.CHECKED_IN);

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final ReceiptRepository receiptRepository;
    private final PayoutRepository payoutRepository;
    private final FeedbackRepository feedbackRepository;
    private final EventRegistrationQueryService registrationQueryService;
    private final EventMapper eventMapper;
    private final Clock appClock;

    /** UC-22. */
    @Override
    public DashboardVO dashboard(Instant from, Instant to) {
        Instant now = Instant.now(appClock);
        long receipts = receiptRepository.sumAmount(null, from, to);
        long refunds = payoutRepository.sumRefund(null, from, to);
        return DashboardVO.builder()
                .activeUsers(userRepository.countByIsActiveTrue())
                .publishedEvents(eventRepository.countByStatusIn(
                        EnumSet.of(EventStatus.PUBLISHED, EventStatus.ONGOING)))
                .openEvents(eventRepository.countRegistrationOpen(now))
                .eventsInPeriod(countEventsInPeriod(from, to))
                .totalRegistrations(registrationRepository.countRegisteredBetween(
                        EnumSet.allOf(RegistrationStatus.class), from, to))
                .validTickets(registrationRepository.countRegisteredBetween(VALID_TICKETS, from, to))
                .checkedIn(registrationRepository.countRegisteredBetween(
                        EnumSet.of(RegistrationStatus.CHECKED_IN), from, to))
                .checkInRate(rate(
                        registrationRepository.countInCompletedEvents(RegistrationStatus.CHECKED_IN, from, to),
                        registrationRepository.countInCompletedEvents(RegistrationStatus.NO_SHOW, from, to)))
                .receiptTotal(receipts)
                .payoutRefundTotal(refunds)
                .penaltyTotal(payoutRepository.sumPenalty(null, from, to))
                .netRevenue(receipts - refunds)
                .pendingPayments(registrationRepository.countByStatus(RegistrationStatus.PENDING_PAYMENT))
                .pendingRefunds(registrationRepository.countByStatus(RegistrationStatus.REFUND_PENDING))
                .upcomingEvents(eventRepository
                        .findUpcomingPublished(now, PageRequest.of(0, UPCOMING_SIZE)).stream()
                        .map(e -> eventMapper.toListVO(e, registrationRepository.countSeatsUsed(e.getId())))
                        .toList())
                .build();
    }

    private long countEventsInPeriod(Instant from, Instant to) {
        if (from == null && to == null) {
            LocalDate first = TimeUtils.today(appClock).withDayOfMonth(1);
            return eventRepository.countStartingBetween(PUBLIC_STATUSES,
                    first.atStartOfDay(TimeUtils.APP_ZONE).toInstant(),
                    first.plusMonths(1).atStartOfDay(TimeUtils.APP_ZONE).toInstant());
        }
        return eventRepository.countStartingBetween(PUBLIC_STATUSES, from, to);
    }

    /** UC-23. */
    @Override
    public EventReportVO eventReport(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException(MsgCode.EVENT_NOT_FOUND));
        Map<RegistrationStatus, Long> counts = registrationQueryService.countByStatus(eventId);
        long checkedIn = counts.get(RegistrationStatus.CHECKED_IN);
        long noShow = counts.get(RegistrationStatus.NO_SHOW);
        long receipts = receiptRepository.sumAmount(eventId, null, null);
        long refunds = payoutRepository.sumRefund(eventId, null, null);
        return EventReportVO.builder()
                .eventId(eventId)
                .title(event.getTitle())
                .eventStatus(event.getStatus())
                .startAt(event.getStartAt())
                .endAt(event.getEndAt())
                .capacity(event.getCapacity())
                .seatsUsed(registrationRepository.countSeatsUsed(eventId))
                .statusCounts(counts)
                .totalRegistrations(counts.values().stream().mapToLong(Long::longValue).sum())
                .confirmed(counts.get(RegistrationStatus.CONFIRMED))
                .checkedIn(checkedIn)
                .noShow(noShow)
                .cancelled(counts.get(RegistrationStatus.CANCELLED)
                        + counts.get(RegistrationStatus.REFUND_PENDING)
                        + counts.get(RegistrationStatus.REFUNDED))
                .waitlisted(counts.get(RegistrationStatus.WAITLISTED))
                .checkInRate(rate(checkedIn, noShow))
                .receiptTotal(receipts)
                .refundTotal(refunds)
                .penaltyTotal(payoutRepository.sumPenalty(eventId, null, null))
                .netRevenue(receipts - refunds)
                .averageRating(feedbackRepository.averageRating(eventId))
                .reviewCount(feedbackRepository.countByEventId(eventId))
                .build();
    }

    @Override
    public byte[] exportEventRegistrationsXlsx(Long eventId, RegistrationStatus status, String q) {
        List<List<Object>> rows = new ArrayList<>();
        registrationQueryService.listAll(eventId, status, q).forEach(r -> rows.add(Arrays.asList(
                r.getCode(), r.getAttendeeName(), r.getAttendeeEmail(), r.getAttendeePhone(),
                StatusLabels.of(r.getStatus()), r.getAmountDue(), r.getReceiptCode(),
                time(r.getRegisteredAt()), time(r.getCheckedInAt()))));
        return ExcelWriter.write(new ExcelWriter.Table("Người đăng ký", List.of(
                "Mã đăng ký", "Họ tên", "Email", "Số điện thoại", "Trạng thái", "Số tiền phải trả (đồng)",
                "Mã phiếu thu", "Thời điểm đăng ký", "Thời điểm check-in"), rows));
    }

    @Override
    public byte[] exportEventReportXlsx(Long eventId) {
        EventReportVO report = eventReport(eventId);
        List<List<Object>> rows = new ArrayList<>();
        rows.add(Arrays.asList("Sự kiện", report.getTitle()));
        rows.add(Arrays.asList("Bắt đầu", time(report.getStartAt())));
        rows.add(Arrays.asList("Kết thúc", time(report.getEndAt())));
        rows.add(Arrays.asList("Sức chứa", report.getCapacity()));
        report.getStatusCounts().forEach((status, count) -> rows.add(Arrays.asList(StatusLabels.of(status), count)));
        rows.add(Arrays.asList("Số người đến", report.getCheckedIn()));
        rows.add(Arrays.asList("Số người vắng", report.getNoShow()));
        rows.add(Arrays.asList("Số người hủy", report.getCancelled()));
        rows.add(Arrays.asList("Tỷ lệ check-in (%)", report.getCheckInRate() == null
                ? null : Math.round(report.getCheckInRate() * 1000) / 10.0));
        rows.add(Arrays.asList("Tổng thu (đồng)", report.getReceiptTotal()));
        rows.add(Arrays.asList("Tổng hoàn (đồng)", report.getRefundTotal()));
        rows.add(Arrays.asList("Tiền phạt giữ lại (đồng)", report.getPenaltyTotal()));
        rows.add(Arrays.asList("Doanh thu ròng (đồng)", report.getNetRevenue()));
        rows.add(Arrays.asList("Điểm đánh giá trung bình", report.getAverageRating()));

        List<List<Object>> reviews = new ArrayList<>();
        feedbackRepository.findByEventId(eventId, Pageable.unpaged()).forEach(f -> reviews.add(Arrays.asList(
                f.getRegistration().getUser().getFullName(), f.getRating(), f.getComment(), time(f.getCreatedAt()))));
        return ExcelWriter.write(
                new ExcelWriter.Table("Báo cáo", List.of("Chỉ tiêu", "Giá trị"), rows),
                new ExcelWriter.Table("Nhận xét", List.of("Người đánh giá", "Số sao", "Nhận xét", "Ngày"), reviews));
    }

    private static Double rate(long checkedIn, long noShow) {
        return checkedIn + noShow == 0 ? null : checkedIn * 1.0 / (checkedIn + noShow);
    }

    private static String time(Instant value) {
        return value == null ? null : TimeUtils.full(value);
    }
}

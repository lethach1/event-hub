package com.eventhub.event.service.impl;

import com.eventhub.cashier.repo.ReceiptRepository;
import com.eventhub.category.entity.Category;
import com.eventhub.category.repo.CategoryRepository;
import com.eventhub.common.api.PageResponse;
import com.eventhub.common.audit.AuditAction;
import com.eventhub.common.audit.AuditService;
import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.exception.FieldValidationException;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.security.EventHubPrincipal;
import com.eventhub.common.security.SecurityUtils;
import com.eventhub.common.util.PageUtils;
import com.eventhub.event.dto.EventCancelDTO;
import com.eventhub.event.dto.EventCreateDTO;
import com.eventhub.event.dto.EventQueryDTO;
import com.eventhub.event.dto.EventUpdateDTO;
import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.event.mapper.EventMapper;
import com.eventhub.event.repo.EventRepository;
import com.eventhub.event.repo.EventSpecifications;
import com.eventhub.event.service.EventCancelResult;
import com.eventhub.event.service.EventService;
import com.eventhub.event.service.EventStateMachine;
import com.eventhub.event.service.EventValidator;
import com.eventhub.event.service.RegistrationWindow;
import com.eventhub.event.vo.EventCancelSummaryVO;
import com.eventhub.event.vo.EventDetailVO;
import com.eventhub.event.vo.EventListVO;
import com.eventhub.event.vo.HomeVO;
import com.eventhub.feedback.entity.Feedback;
import com.eventhub.feedback.repo.FeedbackRepository;
import com.eventhub.feedback.vo.ReviewVO;
import com.eventhub.notification.NotificationService;
import com.eventhub.notification.NotificationService.EventPlan;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.registration.repo.RegistrationRepository;
import com.eventhub.registration.service.RegistrationSnapshot;
import com.eventhub.registration.service.RegistrationStateMachine;
import com.eventhub.registration.service.WaitlistPromotionService;
import com.eventhub.storage.StorageService;
import com.eventhub.user.entity.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EventServiceImpl implements EventService {

    private static final int HOME_SIZE = 6;

    /** Danh sách công khai. */
    private static final Set<EventStatus> LISTED_STATUSES =
            EnumSet.of(EventStatus.PUBLISHED, EventStatus.ONGOING, EventStatus.COMPLETED);

    /** SRS mục 10: chỉ Draft và Hidden bị ẩn với người không phải Admin. */
    private static final Set<EventStatus> ADMIN_ONLY_STATUSES = EnumSet.of(EventStatus.DRAFT, EventStatus.HIDDEN);

    private static final Set<RegistrationStatus> OPEN_REGISTRATIONS = EnumSet.of(
            RegistrationStatus.WAITLISTED, RegistrationStatus.PENDING_PAYMENT, RegistrationStatus.CONFIRMED);

    /** Các lượt đã thu tiền được hoàn khi Admin hủy sự kiện. */
    private static final Set<RegistrationStatus> REFUNDABLE = EnumSet.of(
            RegistrationStatus.CONFIRMED, RegistrationStatus.CHECKED_IN);

    private static final Set<RegistrationStatus> CLOSED_WHEN_CANCELLED = EnumSet.of(
            RegistrationStatus.WAITLISTED, RegistrationStatus.PENDING_PAYMENT,
            RegistrationStatus.CONFIRMED, RegistrationStatus.CHECKED_IN);

    private final EventRepository eventRepository;
    private final CategoryRepository categoryRepository;
    private final RegistrationRepository registrationRepository;
    private final ReceiptRepository receiptRepository;
    private final FeedbackRepository feedbackRepository;
    private final EventMapper eventMapper;
    private final EventStateMachine eventStateMachine;
    private final RegistrationStateMachine registrationStateMachine;
    private final EventValidator eventValidator;
    private final WaitlistPromotionService waitlistPromotionService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final StorageService storageService;
    private final Clock appClock;

    @Override
    public HomeVO home() {
        Instant now = Instant.now(appClock);
        PageRequest top = PageRequest.of(0, HOME_SIZE);
        return HomeVO.builder()
                .upcoming(toListVOs(eventRepository.findUpcomingOpen(now, top)))
                .fewSeats(toListVOs(eventRepository.findFewestSeatsOpen(now, top)))
                .build();
    }

    @Override
    public PageResponse<EventListVO> listPublic(EventQueryDTO query) {
        return list(EventSpecifications.fromQuery(query, LISTED_STATUSES).and(EventSpecifications.listed()), query, 12);
    }

    @Override
    public PageResponse<EventListVO> listAdmin(EventQueryDTO query) {
        Set<EventStatus> statuses = query.getStatus() == null ? null : EnumSet.of(query.getStatus());
        return list(EventSpecifications.fromQuery(query, statuses), query, 20);
    }

    private PageResponse<EventListVO> list(Specification<Event> filter, EventQueryDTO query, int defaultSize) {
        Page<Event> page = eventRepository.findAll(
                filter.and(EventSpecifications.nearestFirst(Instant.now(appClock))),
                PageUtils.of(query.getPage(), query.getSize(), defaultSize, Sort.unsorted()));
        return PageResponse.of(toListVOs(page.getContent()),
                page.getNumber(), page.getSize(), page.getTotalElements());
    }

    @Override
    public EventDetailVO getPublicDetail(Long id) {
        Event event = findVisible(id);
        EventDetailVO.EventDetailVOBuilder vo = toDetailVO(event).toBuilder()
                .averageRating(feedbackRepository.averageRating(id))
                .reviewCount(feedbackRepository.countByEventId(id));
        SecurityUtils.currentUserId()
                .flatMap(userId -> registrationRepository
                        .findFirstByUserIdAndEventIdAndActiveSlot(userId, id, (byte) 1))
                .ifPresent(r -> vo.myRegistrationCode(r.getCode()).myRegistrationStatus(r.getStatus()));
        return vo.build();
    }

    @Override
    public PageResponse<ReviewVO> reviews(Long id, int page, int size) {
        findVisible(id);
        Page<Feedback> result = feedbackRepository.findByEventId(id, PageUtils.of(page, size, 10, Sort.unsorted()));
        return PageResponse.of(result.getContent().stream().map(ReviewVO::of).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @Override
    public EventDetailVO getAdminDetail(Long id) {
        return toDetailVO(findOrThrow(id));
    }

    @Override
    @Transactional
    public EventDetailVO create(EventCreateDTO dto) {
        Event event = eventMapper.toEntity(dto);
        event.setCategory(selectableCategory(dto.getCategoryId()));
        event.setStatus(EventStatus.DRAFT);
        applyDefaults(event);
        eventValidator.validate(event);
        EventDetailVO vo = toDetailVO(eventRepository.save(event));
        auditService.record(AuditAction.CREATE_EVENT, "EVENT", event.getId(), null, vo);
        return vo;
    }

    /** UC-17. */
    @Override
    @Transactional
    public EventDetailVO update(Long id, EventUpdateDTO dto) {
        Event event = lockOrThrow(id);
        if (event.getStatus() == EventStatus.CANCELLED || event.getStatus() == EventStatus.COMPLETED) {
            throw new BusinessException(MsgCode.EVENT_INVALID_STATE);
        }
        if (registrationRepository.countByEventId(id) > 0) {
            assertLockedFieldsUnchanged(event, dto);
        }
        long seatsUsed = registrationRepository.countSeatsUsed(id);
        if (dto.getCapacity() != null && dto.getCapacity() < seatsUsed) {
            throw new FieldValidationException("capacity",
                    "Sức chứa không được nhỏ hơn số chỗ đã đăng ký là " + seatsUsed);
        }

        EventDetailVO before = toDetailVO(event);
        EventPlan planBefore = EventPlan.of(event);
        if (dto.getCategoryId() != null && !dto.getCategoryId().equals(event.getCategory().getId())) {
            event.setCategory(selectableCategory(dto.getCategoryId()));
        }
        eventMapper.updateEntity(dto, event);
        applyClearedFields(event, dto, planBefore);
        eventValidator.validate(event);
        Event saved = eventRepository.saveAndFlush(event);

        if (!planBefore.equals(EventPlan.of(saved))) {
            onPlanChanged(saved, planBefore);
        }
        waitlistPromotionService.fillFreeSeats(saved);
        EventDetailVO after = toDetailVO(saved);
        auditService.record(AuditAction.UPDATE_EVENT, "EVENT", id, before, after);
        return after;
    }

    @Override
    @Transactional
    public EventDetailVO publish(Long id) {
        Event event = lockOrThrow(id);
        eventStateMachine.assertTransition(event.getStatus(), EventStatus.PUBLISHED);
        eventValidator.validate(event);
        EventDetailVO before = toDetailVO(event);
        if (event.getRegisterOpenAt() == null) {
            event.setRegisterOpenAt(Instant.now(appClock));
        }
        if (event.getRegisterCloseAt() == null) {
            event.setRegisterCloseAt(event.getStartAt());
        }
        event.setStatus(EventStatus.PUBLISHED);
        EventDetailVO after = toDetailVO(eventRepository.save(event));
        auditService.record(AuditAction.PUBLISH_EVENT, "EVENT", id, before, after);
        return after;
    }

    @Override
    @Transactional
    public EventDetailVO hide(Long id) {
        Event event = lockOrThrow(id);
        eventStateMachine.assertTransition(event.getStatus(), EventStatus.HIDDEN);
        EventDetailVO before = toDetailVO(event);
        event.setStatus(EventStatus.HIDDEN);
        EventDetailVO after = toDetailVO(eventRepository.save(event));
        auditService.record(AuditAction.HIDE_EVENT, "EVENT", id, before, after);
        return after;
    }

    @Override
    public EventCancelSummaryVO cancelSummary(Long id) {
        eventStateMachine.assertTransition(findOrThrow(id).getStatus(), EventStatus.CANCELLED);
        long affected = registrationRepository.countByEventAndStatuses(id, CLOSED_WHEN_CANCELLED);
        List<Long> paidIds = REFUNDABLE.stream()
                .flatMap(status -> registrationRepository.findByEventAndStatus(id, status).stream())
                .filter(EventServiceImpl::isPaid).map(Registration::getId).toList();
        long refundTotal = paidIds.isEmpty() ? 0 : receiptRepository.findByRegistrationIdIn(paidIds).stream()
                .mapToLong(r -> r.getAmount()).sum();
        return new EventCancelSummaryVO(paidIds.size(), refundTotal, affected - paidIds.size());
    }

    /**
     * BR-13, UC-18.3: lượt đã thu tiền được hoàn đủ, các lượt còn lại bị hủy, kể cả lượt đã check-in.
     */
    @Override
    @Transactional
    public EventCancelResult cancel(Long id, EventCancelDTO dto) {
        Event event = lockOrThrow(id);
        eventStateMachine.assertTransition(event.getStatus(), EventStatus.CANCELLED);
        EventDetailVO before = toDetailVO(event);
        event.setStatus(EventStatus.CANCELLED);
        event.setCancelReason(dto.getReason());
        eventRepository.save(event);

        long refundPending = 0;
        for (Registration reg : registrationRepository.findByEventAndStatusForUpdate(id, CLOSED_WHEN_CANCELLED)) {
            boolean refundable = REFUNDABLE.contains(reg.getStatus()) && isPaid(reg);
            closeForCancelledEvent(reg, refundable, dto.getReason());
            refundPending += refundable ? 1 : 0;
        }
        registrationRepository.flush();
        EventDetailVO after = toDetailVO(event);
        auditService.record(AuditAction.CANCEL_EVENT, "EVENT", id, before, after);
        return new EventCancelResult(after, refundPending);
    }

    private void closeForCancelledEvent(Registration reg, boolean refundable, String reason) {
        RegistrationSnapshot before = RegistrationSnapshot.of(reg);
        RegistrationStatus to = refundable ? RegistrationStatus.REFUND_PENDING : RegistrationStatus.CANCELLED;
        registrationStateMachine.assertTransition(reg.getStatus(), to);
        reg.setStatus(to);
        if (!refundable) {
            reg.clearActiveSlot();
        }
        reg.setHoldExpiresAt(null);
        reg.setCancelReason(reason);
        reg.setCancelledBy(SecurityUtils.requireCurrentUserId());
        registrationRepository.save(reg);
        auditService.record(AuditAction.CANCEL_REGISTRATION, "REGISTRATION", reg.getId(),
                before, RegistrationSnapshot.of(reg));
        notificationService.eventCancelled(reg, reason, refundable);
    }

    @Override
    @Transactional
    public EventDetailVO cloneEvent(Long id) {
        Event source = findOrThrow(id);
        Event clone = eventMapper.cloneEntity(source);
        clone.setCategory(source.getCategory());
        clone.setTitle(truncate("Bản sao - " + source.getTitle(), 200));
        clone.setStatus(EventStatus.DRAFT);
        clone.setCoverImage(storageService.copyCover(source.getCoverImage()));
        EventDetailVO vo = toDetailVO(eventRepository.save(clone));
        auditService.record(AuditAction.CLONE_EVENT, "EVENT", clone.getId(), Map.of("sourceEventId", id), vo);
        return vo;
    }

    /** BR-18. */
    @Override
    @Transactional
    public void delete(Long id) {
        Event event = lockOrThrow(id);
        if (registrationRepository.countByEventId(id) > 0) {
            throw new BusinessException(MsgCode.MSG_40);
        }
        if (event.getStatus() != EventStatus.DRAFT) {
            throw new BusinessException(MsgCode.EVENT_INVALID_STATE);
        }
        EventDetailVO before = toDetailVO(event);
        eventRepository.delete(event);
        eventRepository.flush();
        auditService.record(AuditAction.DELETE_EVENT, "EVENT", id, before, null);
        storageService.deleteIfExists(event.getCoverImage());
    }

    @Override
    @Transactional
    public EventDetailVO uploadCover(Long id, MultipartFile file) {
        Event event = lockOrThrow(id);
        String old = event.getCoverImage();
        event.setCoverImage(storageService.storeCover(file));
        EventDetailVO vo = toDetailVO(eventRepository.saveAndFlush(event));
        storageService.deleteIfExists(old);
        return vo;
    }

    private static void assertLockedFieldsUnchanged(Event event, EventUpdateDTO dto) {
        if (dto.getTicketPrice() != null && !dto.getTicketPrice().equals(event.getTicketPrice())) {
            throw new FieldValidationException("ticketPrice",
                    "Sự kiện đã có người đăng ký, không sửa được giá vé");
        }
        if (dto.getFormat() != null && dto.getFormat() != event.getFormat()) {
            throw new FieldValidationException("format",
                    "Sự kiện đã có người đăng ký, không sửa được hình thức");
        }
    }

    /** Các trường được phép rỗng: client gửi null tường minh nghĩa là xóa giá trị. */
    private static void applyClearedFields(Event event, EventUpdateDTO dto, EventPlan before) {
        if (dto.isProvided("description")) {
            event.setDescription(dto.getDescription());
        }
        if (dto.isProvided("location")) {
            event.setLocation(dto.getLocation());
        }
        if (dto.isProvided("onlineLink")) {
            event.setOnlineLink(dto.getOnlineLink());
        }
        if (dto.isProvided("reminderHours2")) {
            event.setReminderHours2(dto.getReminderHours2());
        }
        if (dto.isProvided("registerOpenAt")) {
            event.setRegisterOpenAt(dto.getRegisterOpenAt());
        }
        if (dto.isProvided("registerCloseAt")) {
            event.setRegisterCloseAt(dto.getRegisterCloseAt());
        } else if (event.getRegisterCloseAt() != null && event.getRegisterCloseAt().equals(before.startAt())) {
            // Hạn đăng ký đang theo mặc định "= giờ bắt đầu" thì dời theo giờ bắt đầu mới.
            event.setRegisterCloseAt(event.getStartAt());
        }
    }

    /** Đổi giờ hoặc địa điểm: báo cho người đã đăng ký (EM-09) và giữ hạn thanh toán không quá giờ bắt đầu (BR-05). */
    private void onPlanChanged(Event event, EventPlan before) {
        Instant now = Instant.now(appClock);
        for (Registration reg : registrationRepository
                .findByEventAndStatusForUpdate(event.getId(), OPEN_REGISTRATIONS)) {
            if (reg.getHoldExpiresAt() != null && reg.getHoldExpiresAt().isAfter(event.getStartAt())) {
                reg.setHoldExpiresAt(event.getStartAt());
                registrationRepository.save(reg);
            }
            notificationService.eventChanged(reg, before, now);
        }
    }

    private static void applyDefaults(Event event) {
        event.setHoldHours(Objects.requireNonNullElse(event.getHoldHours(), 48));
        event.setWaitlistEnabled(Objects.requireNonNullElse(event.getWaitlistEnabled(), true));
        event.setReminderEnabled(Objects.requireNonNullElse(event.getReminderEnabled(), true));
        event.setReminderHours1(Objects.requireNonNullElse(event.getReminderHours1(), 24));
        event.setSelfCancelEnabled(Objects.requireNonNullElse(event.getSelfCancelEnabled(), true));
        event.setSelfCancelBeforeHours(Objects.requireNonNullElse(event.getSelfCancelBeforeHours(), 0));
        event.setCheckinOpenMinutes(Objects.requireNonNullElse(event.getCheckinOpenMinutes(), 60));
        event.setFeedbackEnabled(Objects.requireNonNullElse(event.getFeedbackEnabled(), true));
        event.setNoshowPenaltyEnabled(
                Objects.requireNonNullElse(event.getNoshowPenaltyEnabled(), event.getTicketPrice() == 0));
    }

    /** UC-20: danh mục đang ẩn không chọn được cho sự kiện mới. */
    private Category selectableCategory(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new FieldValidationException("categoryId", "Danh mục không tồn tại"));
        if (!Boolean.TRUE.equals(category.getIsVisible())) {
            throw new FieldValidationException("categoryId", "Danh mục đang ẩn, không chọn được");
        }
        return category;
    }

    private List<EventListVO> toListVOs(List<Event> events) {
        if (events.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> seats = registrationRepository
                .countByEvents(events.stream().map(Event::getId).toList(), RegistrationStatus.SEAT_HOLDING).stream()
                .collect(Collectors.toMap(RegistrationRepository.EventCount::getEventId,
                        RegistrationRepository.EventCount::getTotal));
        return events.stream().map(e -> eventMapper.toListVO(e, seats.getOrDefault(e.getId(), 0L))).toList();
    }

    private EventDetailVO toDetailVO(Event event) {
        return eventMapper.toDetailVO(event, registrationRepository.countSeatsUsed(event.getId())).toBuilder()
                .hasRegistrations(registrationRepository.countByEventId(event.getId()) > 0)
                .registrationOpen(RegistrationWindow.isOpen(event, Instant.now(appClock)))
                .build();
    }

    private Event findVisible(Long id) {
        Event event = findOrThrow(id);
        boolean adminOnly = ADMIN_ONLY_STATUSES.contains(event.getStatus()) || event.getUnlisted();
        if (adminOnly && !isAdmin()) {
            throw new NotFoundException(MsgCode.EVENT_NOT_FOUND);
        }
        return event;
    }

    private Event findOrThrow(Long id) {
        return eventRepository.findById(id).orElseThrow(() -> new NotFoundException(MsgCode.EVENT_NOT_FOUND));
    }

    private Event lockOrThrow(Long id) {
        return eventRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(MsgCode.EVENT_NOT_FOUND));
    }

    private static boolean isPaid(Registration reg) {
        return reg.getAmountDue() > 0;
    }

    private static boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof EventHubPrincipal principal
                && principal.getRole() == UserRole.ADMIN;
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}

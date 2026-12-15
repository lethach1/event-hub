package com.eventhub.event.service.impl;

import com.eventhub.category.entity.Category;
import com.eventhub.category.repo.CategoryRepository;
import com.eventhub.common.api.PageResponse;
import com.eventhub.common.audit.AuditAction;
import com.eventhub.common.audit.AuditService;
import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.security.EventHubPrincipal;
import com.eventhub.event.dto.EventCancelDTO;
import com.eventhub.event.dto.EventCreateDTO;
import com.eventhub.event.dto.EventQueryDTO;
import com.eventhub.event.dto.EventUpdateDTO;
import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventFormat;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.event.mapper.EventMapper;
import com.eventhub.event.repo.EventRepository;
import com.eventhub.event.repo.EventSpecifications;
import com.eventhub.event.service.EventService;
import com.eventhub.event.service.EventStateMachine;
import com.eventhub.event.vo.EventDetailVO;
import com.eventhub.event.vo.EventListVO;
import com.eventhub.event.vo.HomeVO;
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
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EventServiceImpl implements EventService {

    private static final Set<EventStatus> PUBLIC_STATUSES =
            EnumSet.of(EventStatus.PUBLISHED, EventStatus.ONGOING, EventStatus.COMPLETED);

    private final EventRepository eventRepository;
    private final CategoryRepository categoryRepository;
    private final EventMapper eventMapper;
    private final EventStateMachine eventStateMachine;
    private final AuditService auditService;
    private final StorageService storageService;
    private final Clock appClock;

    @Override
    public HomeVO home() {
        Instant now = Instant.now(appClock);
        List<Event> events = eventRepository
                .findTop12ByStatusInAndStartAtGreaterThanEqualOrderByStartAtAsc(
                        EnumSet.of(EventStatus.PUBLISHED, EventStatus.ONGOING), now);
        List<EventListVO> upcoming = events.stream().map(this::toListVO).toList();
        return HomeVO.builder().upcoming(upcoming).build();
    }

    @Override
    public PageResponse<EventListVO> listPublic(EventQueryDTO query) {
        PageRequest pageable = pageRequest(query, 12);
        Specification<Event> spec = EventSpecifications.fromQuery(query, PUBLIC_STATUSES);
        Page<Event> page = eventRepository.findAll(spec, pageable);
        List<EventListVO> items = page.getContent().stream()
                .map(this::toListVO)
                .filter(vo -> !Boolean.TRUE.equals(query.getHasSeats()) || vo.getSeatsLeft() > 0)
                .toList();
        if (Boolean.TRUE.equals(query.getHasSeats())) {
            return PageResponse.of(items, page.getNumber(), page.getSize(), items.size());
        }
        return PageResponse.of(items, page.getNumber(), page.getSize(), page.getTotalElements());
    }

    @Override
    public EventDetailVO getPublicDetail(Long id) {
        Event event = findOrThrow(id);
        if (!PUBLIC_STATUSES.contains(event.getStatus()) && !isAdmin()) {
            throw new NotFoundException(MsgCode.MSG_07);
        }
        return toDetailVO(event);
    }

    @Override
    public PageResponse<EventListVO> listAdmin(EventQueryDTO query) {
        PageRequest pageable = pageRequest(query, 20);
        Specification<Event> spec = EventSpecifications.fromQuery(query, null);
        Page<Event> page = eventRepository.findAll(spec, pageable);
        return PageResponse.of(
                page.getContent().stream().map(this::toListVO).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements());
    }

    @Override
    public EventDetailVO getAdminDetail(Long id) {
        return toDetailVO(findOrThrow(id));
    }

    @Override
    @Transactional
    public EventDetailVO create(EventCreateDTO dto) {
        validateScheduleAndFormat(dto.getFormat(), dto.getLocation(), dto.getOnlineLink(),
                dto.getStartAt(), dto.getEndAt());
        Category category = categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_41));

        Event event = eventMapper.toEntity(dto);
        event.setCategory(category);
        event.setStatus(EventStatus.DRAFT);
        applyDefaults(event);
        Event saved = eventRepository.save(event);
        EventDetailVO vo = toDetailVO(saved);
        auditService.record(AuditAction.CREATE_EVENT, "EVENT", saved.getId(), null, vo);
        return vo;
    }

    @Override
    @Transactional
    public EventDetailVO update(Long id, EventUpdateDTO dto) {
        Event event = eventRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_07));
        if (event.getStatus() == EventStatus.CANCELLED || event.getStatus() == EventStatus.COMPLETED) {
            throw new BusinessException(MsgCode.MSG_26);
        }

        long regCount = eventRepository.countRegistrations(id);
        if (regCount > 0) {
            if (dto.getTicketPrice() != null && !dto.getTicketPrice().equals(event.getTicketPrice())) {
                throw new BusinessException(MsgCode.MSG_26);
            }
            if (dto.getFormat() != null && dto.getFormat() != event.getFormat()) {
                throw new BusinessException(MsgCode.MSG_26);
            }
        }
        if (dto.getCapacity() != null) {
            long used = eventRepository.countSeatsUsed(id);
            if (dto.getCapacity() < used) {
                throw new BusinessException(MsgCode.MSG_29);
            }
        }

        EventFormat format = dto.getFormat() != null ? dto.getFormat() : event.getFormat();
        String location = dto.getLocation() != null ? dto.getLocation() : event.getLocation();
        String onlineLink = dto.getOnlineLink() != null ? dto.getOnlineLink() : event.getOnlineLink();
        Instant startAt = dto.getStartAt() != null ? dto.getStartAt() : event.getStartAt();
        Instant endAt = dto.getEndAt() != null ? dto.getEndAt() : event.getEndAt();
        validateScheduleAndFormat(format, location, onlineLink, startAt, endAt);

        if (dto.getCategoryId() != null) {
            Category category = categoryRepository.findById(dto.getCategoryId())
                    .orElseThrow(() -> new NotFoundException(MsgCode.MSG_41));
            event.setCategory(category);
        }
        eventMapper.updateEntity(dto, event);
        return toDetailVO(eventRepository.save(event));
    }

    @Override
    @Transactional
    public EventDetailVO publish(Long id) {
        Event event = eventRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_07));
        eventStateMachine.assertTransition(event.getStatus(), EventStatus.PUBLISHED);
        assertPublishable(event);

        EventDetailVO before = toDetailVO(event);
        Instant now = Instant.now(appClock);
        if (event.getRegisterOpenAt() == null) {
            event.setRegisterOpenAt(now);
        }
        if (event.getRegisterCloseAt() == null) {
            event.setRegisterCloseAt(event.getStartAt());
        }
        event.setStatus(EventStatus.PUBLISHED);
        Event saved = eventRepository.save(event);
        EventDetailVO after = toDetailVO(saved);
        auditService.record(AuditAction.PUBLISH_EVENT, "EVENT", id, before, after);
        return after;
    }

    @Override
    @Transactional
    public EventDetailVO hide(Long id) {
        Event event = eventRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_07));
        eventStateMachine.assertTransition(event.getStatus(), EventStatus.HIDDEN);
        EventDetailVO before = toDetailVO(event);
        event.setStatus(EventStatus.HIDDEN);
        Event saved = eventRepository.save(event);
        EventDetailVO after = toDetailVO(saved);
        auditService.record(AuditAction.HIDE_EVENT, "EVENT", id, before, after);
        return after;
    }

    @Override
    @Transactional
    public EventDetailVO cancel(Long id, EventCancelDTO dto) {
        Event event = eventRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_07));
        eventStateMachine.assertTransition(event.getStatus(), EventStatus.CANCELLED);
        EventDetailVO before = toDetailVO(event);
        event.setStatus(EventStatus.CANCELLED);
        event.setCancelReason(dto.getReason().trim());
        eventRepository.cancelOpenRegistrations(id, dto.getReason().trim());
        Event saved = eventRepository.save(event);
        EventDetailVO after = toDetailVO(saved);
        auditService.record(AuditAction.CANCEL_EVENT, "EVENT", id, before, after);
        return after;
    }

    @Override
    @Transactional
    public EventDetailVO cloneEvent(Long id) {
        Event source = findOrThrow(id);
        Event clone = eventMapper.cloneEntity(source);
        clone.setCategory(source.getCategory());
        clone.setTitle(truncate("Copy of " + source.getTitle(), 200));
        clone.setStatus(EventStatus.DRAFT);
        clone.setCancelReason(null);
        clone.setCoverImage(null);
        return toDetailVO(eventRepository.save(clone));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Event event = findOrThrow(id);
        if (event.getStatus() != EventStatus.DRAFT) {
            throw new BusinessException(MsgCode.MSG_26);
        }
        if (eventRepository.countRegistrations(id) > 0) {
            throw new BusinessException(MsgCode.MSG_27);
        }
        storageService.deleteIfExists(event.getCoverImage());
        eventRepository.delete(event);
    }

    @Override
    @Transactional
    public EventDetailVO uploadCover(Long id, MultipartFile file) {
        Event event = eventRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_07));
        String old = event.getCoverImage();
        String relative = storageService.storeCover(file);
        event.setCoverImage(relative);
        Event saved = eventRepository.save(event);
        storageService.deleteIfExists(old);
        return toDetailVO(saved);
    }

    private void assertPublishable(Event event) {
        if (event.getTitle() == null || event.getTitle().isBlank()
                || event.getCategory() == null
                || event.getStartAt() == null
                || event.getEndAt() == null
                || event.getCapacity() == null
                || event.getCapacity() <= 0) {
            throw new BusinessException(MsgCode.MSG_28);
        }
        validateScheduleAndFormat(event.getFormat(), event.getLocation(), event.getOnlineLink(),
                event.getStartAt(), event.getEndAt());
    }

    private void validateScheduleAndFormat(EventFormat format, String location, String onlineLink,
                                           Instant startAt, Instant endAt) {
        if (startAt == null || endAt == null || !endAt.isAfter(startAt)) {
            throw new BusinessException(MsgCode.MSG_28);
        }
        if (format == EventFormat.OFFLINE && (location == null || location.isBlank())) {
            throw new BusinessException(MsgCode.MSG_28);
        }
        if (format == EventFormat.ONLINE && (onlineLink == null || onlineLink.isBlank())) {
            throw new BusinessException(MsgCode.MSG_28);
        }
    }

    private void applyDefaults(Event event) {
        if (event.getHoldHours() == null) {
            event.setHoldHours(48);
        }
        if (event.getWaitlistEnabled() == null) {
            event.setWaitlistEnabled(true);
        }
        if (event.getReminderEnabled() == null) {
            event.setReminderEnabled(true);
        }
        if (event.getReminderHours1() == null) {
            event.setReminderHours1(24);
        }
        if (event.getSelfCancelEnabled() == null) {
            event.setSelfCancelEnabled(true);
        }
        if (event.getSelfCancelBeforeHours() == null) {
            event.setSelfCancelBeforeHours(0);
        }
        if (event.getCheckinOpenMinutes() == null) {
            event.setCheckinOpenMinutes(60);
        }
        if (event.getFeedbackEnabled() == null) {
            event.setFeedbackEnabled(true);
        }
        if (event.getNoshowPenaltyEnabled() == null) {
            event.setNoshowPenaltyEnabled(true);
        }
        if (event.getTicketPrice() == null) {
            event.setTicketPrice(0L);
        }
    }

    private EventListVO toListVO(Event event) {
        return eventMapper.toListVO(event, eventRepository.countSeatsUsed(event.getId()));
    }

    private EventDetailVO toDetailVO(Event event) {
        return eventMapper.toDetailVO(event, eventRepository.countSeatsUsed(event.getId()));
    }

    private Event findOrThrow(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_07));
    }

    private PageRequest pageRequest(EventQueryDTO query, int defaultSize) {
        int size = query.getSize() > 0 ? Math.min(query.getSize(), 100) : defaultSize;
        int page = Math.max(query.getPage(), 0);
        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "startAt"));
    }

    private boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof EventHubPrincipal principal)) {
            return false;
        }
        return principal.getRole() == UserRole.ADMIN;
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}

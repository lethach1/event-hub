package com.eventhub.registration.service;

import com.eventhub.cashier.entity.Receipt;
import com.eventhub.cashier.repo.ReceiptRepository;
import com.eventhub.common.api.PageResponse;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.util.PageUtils;
import com.eventhub.event.repo.EventRepository;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.registration.repo.RegistrationRepository;
import com.eventhub.registration.vo.RegistrationAdminVO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** UC-19: danh sách người đăng ký của một sự kiện dành cho Admin. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EventRegistrationQueryService {

    private static final Sort ORDER = Sort.by("registeredAt", "id");

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final ReceiptRepository receiptRepository;

    public PageResponse<RegistrationAdminVO> list(Long eventId, RegistrationStatus status, String q,
                                                  int page, int size) {
        requireEvent(eventId);
        Page<Registration> result = registrationRepository.search(statuses(status), eventId,
                PageUtils.containsPattern(q), PageUtils.of(page, size, 20, ORDER));
        return PageResponse.of(toVOs(result.getContent()),
                result.getNumber(), result.getSize(), result.getTotalElements());
    }

    /** Toàn bộ danh sách theo bộ lọc, dùng cho file Excel. */
    public List<RegistrationAdminVO> listAll(Long eventId, RegistrationStatus status, String q) {
        requireEvent(eventId);
        return toVOs(registrationRepository.search(statuses(status), eventId,
                PageUtils.containsPattern(q), Pageable.unpaged(ORDER)).getContent());
    }

    /** Luôn trả đủ mọi trạng thái, kể cả trạng thái có 0 lượt. */
    public Map<RegistrationStatus, Long> countByStatus(Long eventId) {
        requireEvent(eventId);
        Map<RegistrationStatus, Long> counts = new EnumMap<>(RegistrationStatus.class);
        for (RegistrationStatus status : RegistrationStatus.values()) {
            counts.put(status, 0L);
        }
        registrationRepository.countStatusesByEvent(eventId).forEach(c -> counts.put(c.getStatus(), c.getTotal()));
        return counts;
    }

    private List<RegistrationAdminVO> toVOs(List<Registration> registrations) {
        if (registrations.isEmpty()) {
            return List.of();
        }
        Map<Long, String> receiptCodes = receiptRepository
                .findByRegistrationIdIn(registrations.stream().map(Registration::getId).toList()).stream()
                .collect(Collectors.toMap(r -> r.getRegistration().getId(), Receipt::getCode));
        return registrations.stream().map(r -> RegistrationAdminVO.builder()
                .id(r.getId())
                .code(r.getCode())
                .attendeeName(r.getUser().getFullName())
                .attendeeEmail(r.getUser().getEmail())
                .attendeePhone(r.getUser().getPhone())
                .status(r.getStatus())
                .amountDue(r.getAmountDue())
                .receiptCode(receiptCodes.get(r.getId()))
                .registeredAt(r.getRegisteredAt())
                .checkedInAt(r.getCheckedInAt())
                .build()).toList();
    }

    private void requireEvent(Long eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new NotFoundException(MsgCode.EVENT_NOT_FOUND);
        }
    }

    private static Set<RegistrationStatus> statuses(RegistrationStatus status) {
        return status == null ? EnumSet.allOf(RegistrationStatus.class) : EnumSet.of(status);
    }
}

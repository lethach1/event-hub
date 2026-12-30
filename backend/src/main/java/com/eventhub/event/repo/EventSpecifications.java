package com.eventhub.event.repo;

import com.eventhub.common.util.PageUtils;
import com.eventhub.event.dto.EventQueryDTO;
import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class EventSpecifications {

    private EventSpecifications() {
    }

    public static Specification<Event> fromQuery(EventQueryDTO query, Collection<EventStatus> statuses) {
        return (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (statuses != null && !statuses.isEmpty()) {
                predicates.add(root.get("status").in(statuses));
            }
            if (query.getCategoryId() != null) {
                predicates.add(cb.equal(root.get("category").get("id"), query.getCategoryId()));
            }
            if (query.getFormat() != null) {
                predicates.add(cb.equal(root.get("format"), query.getFormat()));
            }
            if (Boolean.TRUE.equals(query.getFreeOnly())) {
                predicates.add(cb.equal(root.get("ticketPrice"), 0L));
            }
            if (Boolean.TRUE.equals(query.getPaidOnly())) {
                predicates.add(cb.greaterThan(root.get("ticketPrice"), 0L));
            }
            if (query.getFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("startAt"), query.getFrom()));
            }
            if (query.getTo() != null) {
                // Mốc cuối không tính, giống sổ thu chi và dashboard.
                predicates.add(cb.lessThan(root.get("startAt"), query.getTo()));
            }
            String pattern = PageUtils.containsPattern(query.getQ());
            if (pattern != null) {
                predicates.add(cb.like(cb.lower(root.get("title")), pattern, '!'));
            }
            if (query.getHasSeats() != null) {
                Expression<Integer> capacity = root.get("capacity");
                Subquery<Long> used = seatsUsed(root, cq, cb);
                predicates.add(query.getHasSeats()
                        ? cb.lt(used, capacity) : cb.ge(used, capacity));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    /** Bỏ các sự kiện đã kết thúc khi đang ẩn. */
    public static Specification<Event> listed() {
        return (root, cq, cb) -> cb.isFalse(root.get("unlisted"));
    }

    /**
     * UC-06 "thời gian bắt đầu gần nhất trước": sự kiện chưa kết thúc xếp trước, theo giờ bắt đầu tăng dần;
     * sự kiện đã kết thúc xếp sau, mới nhất trước.
     */
    public static Specification<Event> nearestFirst(Instant now) {
        return (root, cq, cb) -> {
            if (cq != null && cq.getResultType() != Long.class && cq.getResultType() != long.class) {
                Expression<Instant> start = root.get("startAt");
                Predicate ended = cb.lessThan(root.get("endAt"), now);
                cq.orderBy(
                        cb.asc(cb.<Integer>selectCase().when(ended, 1).otherwise(0)),
                        cb.asc(cb.<Instant>selectCase().when(ended, cb.nullLiteral(Instant.class)).otherwise(start)),
                        cb.desc(start),
                        cb.asc(root.get("id")));
            }
            return cb.conjunction();
        };
    }

    private static Subquery<Long> seatsUsed(Root<Event> root, CriteriaQuery<?> cq, CriteriaBuilder cb) {
        Subquery<Long> sub = cq.subquery(Long.class);
        Root<Registration> reg = sub.from(Registration.class);
        return sub.select(cb.count(reg)).where(
                cb.equal(reg.get("event"), root),
                reg.get("status").in(RegistrationStatus.SEAT_HOLDING));
    }
}

package com.eventhub.event.repo;

import com.eventhub.event.dto.EventQueryDTO;
import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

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
                predicates.add(cb.lessThanOrEqualTo(root.get("startAt"), query.getTo()));
            }
            if (query.getQ() != null && !query.getQ().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("title")), query.getQ().trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}

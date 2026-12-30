package com.eventhub.cashier.repo;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

/** Phân trang chung cho phiếu thu và phiếu chi ngay ở DB, mới nhất trước. */
@Repository
@RequiredArgsConstructor
public class LedgerQueryRepository {

    public enum VoucherType {
        ALL,
        PT,
        PC
    }

    public record Entry(String type, Long id) {
    }

    private static final String RECEIPTS = """
            SELECT 'PT' AS type, v.id AS id, v.createdAt AS createdAt FROM Receipt v
            """;
    private static final String PAYOUTS = """
            SELECT 'PC' AS type, v.id AS id, v.createdAt AS createdAt FROM Payout v
            """;
    private static final String FILTER = """
             WHERE (:eventId IS NULL OR v.registration.event.id = :eventId)
               AND (:from IS NULL OR v.createdAt >= :from)
               AND (:to IS NULL OR v.createdAt < :to)
            """;

    private final EntityManager entityManager;

    public List<Entry> findPage(VoucherType type, Long eventId, Instant from, Instant to, int page, int size) {
        String source = switch (type) {
            case PT -> RECEIPTS + FILTER;
            case PC -> PAYOUTS + FILTER;
            case ALL -> RECEIPTS + FILTER + " UNION ALL " + PAYOUTS + FILTER;
        };
        TypedQuery<Object[]> query = entityManager.createQuery(
                "SELECT l.type, l.id FROM (" + source + ") l ORDER BY l.createdAt DESC, l.type, l.id DESC",
                Object[].class);
        bind(query, eventId, from, to);
        return query.setFirstResult(page * size).setMaxResults(size).getResultList().stream()
                .map(row -> new Entry((String) row[0], (Long) row[1]))
                .toList();
    }

    public long count(VoucherType type, Long eventId, Instant from, Instant to) {
        long receipts = type == VoucherType.PC ? 0 : count("Receipt", eventId, from, to);
        long payouts = type == VoucherType.PT ? 0 : count("Payout", eventId, from, to);
        return receipts + payouts;
    }

    private long count(String entity, Long eventId, Instant from, Instant to) {
        TypedQuery<Long> query = entityManager.createQuery("SELECT COUNT(v) FROM " + entity + " v" + FILTER, Long.class);
        bind(query, eventId, from, to);
        return query.getSingleResult();
    }

    private static void bind(Query query, Long eventId, Instant from, Instant to) {
        query.setParameter("eventId", eventId).setParameter("from", from).setParameter("to", to);
    }
}

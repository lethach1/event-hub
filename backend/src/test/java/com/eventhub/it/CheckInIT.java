package com.eventhub.it;

import com.eventhub.event.entity.Event;
import com.eventhub.user.entity.User;
import org.junit.jupiter.api.Test;

import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

import static org.assertj.core.api.Assertions.assertThat;

class CheckInIT extends IntegrationTestBase {

    private Response scan(Event event, String value) throws Exception {
        return post("/checkin/events/" + event.getId() + "/scan", staff, Map.of("qrToken", value, "code", value));
    }

    @Test
    void acceptsQrAndTypedCodeExactlyOnce() throws Exception {
        Event event = event(0, 5);
        User user = attendee();
        String byQr = register(user, event);
        String byCode = register(attendee(), event);
        String qr = jdbc.queryForObject("SELECT qr_token FROM registrations WHERE code=?", String.class, byQr);
        goTo(event.getStartAt().minus(60, ChronoUnit.MINUTES));
        Response ok = scan(event, qr).ok();
        assertThat(ok.code()).isEqualTo("MSG-37");
        assertThat(ok.data().path("attendeeName").asText()).isEqualTo(user.getFullName());
        scan(event, byCode).ok();
        assertThat(scan(event, qr).code()).isEqualTo("MSG-36");
        assertThat(get("/my/registrations/" + byQr, user).data().path("qrToken").isNull())
                .as("đã check-in thì không trả QR nữa").isTrue();
        assertThat(get("/checkin/events/" + event.getId() + "/stats", staff).data().path("checkedIn").asInt())
                .isEqualTo(2);
    }

    @Test
    void returnsSpecificMessageForEachFailure() throws Exception {
        Event event = event(100_000, 5);
        Event other = event(0, 5);
        String pending = register(attendee(), event);
        String wrongEvent = register(attendee(), other);
        User canceller = attendee();
        String cancelled = register(canceller, event);
        post("/my/registrations/" + cancelled + "/cancel", canceller, "{}").ok();

        assertThat(scan(event, "KHONGCO").code()).isEqualTo("MSG-30");
        Response wrong = scan(event, wrongEvent);
        assertThat(wrong.code()).isEqualTo("MSG-31");
        assertThat(wrong.message()).contains(other.getTitle());
        assertThat(scan(event, pending).code()).as("chưa đến giờ mở").isEqualTo("MSG-32");
        goTo(event.getStartAt().minus(30, ChronoUnit.MINUTES));
        assertThat(scan(event, pending).code()).isEqualTo("MSG-34");
        Response rejected = scan(event, cancelled);
        assertThat(rejected.code()).isEqualTo("MSG-35");
        assertThat(rejected.data().path("attendeeName").asText()).isEqualTo(canceller.getFullName());
        goTo(event.getEndAt().plusSeconds(1));
        assertThat(scan(event, pending).code()).isEqualTo("MSG-33");
    }

    @Test
    void ticketOfHiddenEventStaysValid() throws Exception {
        Event event = event(0, 5);
        String code = register(attendee(), event);
        post("/admin/events/" + event.getId() + "/hide", admin, null).ok();
        goTo(event.getStartAt());
        assertThat(get("/checkin/events", staff).ok().data()).hasSize(1);
        scan(event, code).ok();
    }

    @Test
    void doubleScanRaceSucceedsOnce() throws Exception {
        Event event = event(0, 5);
        String code = register(attendee(), event);
        goTo(event.getStartAt());
        Callable<String> task = () -> scan(event, code).code();
        List<String> codes = concurrently(List.of(task, task, task, task));
        assertThat(codes).containsOnlyOnce("MSG-37");
        assertThat(codes.stream().filter("MSG-36"::equals)).hasSize(3);
    }

    /** Quét vé từng khóa ngược thứ tự với hủy/sửa sự kiện nên Admin gần như luôn bị báo xung đột khi cửa đang đông. */
    @Test
    void adminCanEditAndCancelEventWhileTicketsAreBeingScanned() throws Exception {
        for (int round = 0; round < 3; round++) {
            Event event = event(0, 6);
            List<String> codes = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                codes.add(register(attendee(), event));
            }
            goTo(event.getStartAt().minus(30, ChronoUnit.MINUTES));
            String path = "/admin/events/" + event.getId();

            List<String> editing = concurrently(List.of(
                    () -> put(path, admin, "{\"capacity\":9}").code(),
                    () -> scan(event, codes.get(0)).code(), () -> scan(event, codes.get(1)).code(),
                    () -> scan(event, codes.get(2)).code()));
            assertThat(editing).as("sửa sự kiện, vòng " + round).doesNotContain("CONFLICT");
            assertThat(editing.stream().filter("MSG-37"::equals)).hasSize(3);

            List<String> cancelling = concurrently(List.of(
                    () -> post(path + "/cancel", admin, "{\"reason\":\"Mất điện\"}").code(),
                    () -> scan(event, codes.get(3)).code(), () -> scan(event, codes.get(4)).code(),
                    () -> scan(event, codes.get(5)).code()));
            assertThat(cancelling).as("hủy sự kiện, vòng " + round).contains("MSG-41").doesNotContain("CONFLICT");
            for (String code : codes) {
                assertThat(statusOf(code)).isEqualTo("CANCELLED");
            }
        }
    }
}

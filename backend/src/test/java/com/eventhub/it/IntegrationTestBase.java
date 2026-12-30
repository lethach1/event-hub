package com.eventhub.it;

import com.eventhub.category.entity.Category;
import com.eventhub.category.repo.CategoryRepository;
import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventFormat;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.event.repo.EventRepository;
import com.eventhub.notification.EmailGateway;
import com.eventhub.security.JwtService;
import com.eventhub.user.entity.User;
import com.eventhub.user.entity.UserRole;
import com.eventhub.user.repo.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/** Chạy toàn bộ ứng dụng (security, controller, service, JPA) trên MySQL thật với docs/sql/schema.sql. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("it")
@Import(IntegrationTestBase.TestBeans.class)
abstract class IntegrationTestBase {

    static final String PASSWORD = "Matkhau123";
    private static final String PASSWORD_HASH = new BCryptPasswordEncoder(4).encode(PASSWORD);
    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    MutableClock clock;
    @Autowired
    RecordingEmailGateway emails;
    @Autowired
    UserRepository users;
    @Autowired
    EventRepository events;
    @Autowired
    CategoryRepository categories;
    @Autowired
    JwtService jwt;
    @Autowired
    ThreadPoolTaskExecutor mailExecutor;

    User admin;
    User cashier;
    User staff;
    Category category;

    @TestConfiguration
    static class TestBeans {

        /** Tạo lại bảng theo đúng docs/sql/schema.sql ngay khi có DataSource, trước khi Hibernate kiểm tra schema. */
        @Bean
        static BeanPostProcessor schemaCreator() {
            return new BeanPostProcessor() {
                @Override
                public Object postProcessAfterInitialization(Object bean, String name) {
                    if (bean instanceof DataSource dataSource) {
                        createSchema(dataSource);
                    }
                    return bean;
                }
            };
        }

        private static void createSchema(DataSource dataSource) {
            String database = new JdbcTemplate(dataSource).queryForObject("SELECT DATABASE()", String.class);
            assertThat(database).as("chỉ được chạy trên DB test").endsWith("_test");
            try {
                String ddl = Files.readString(Path.of("..", "docs", "sql", "schema.sql"))
                        .replaceAll("\\beventhub\\b", database);
                new ResourceDatabasePopulator(false, false, "UTF-8",
                        new ByteArrayResource(ddl.getBytes(StandardCharsets.UTF_8))).execute(dataSource);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock();
        }

        @Bean
        @Primary
        RecordingEmailGateway testEmailGateway() {
            return new RecordingEmailGateway();
        }
    }

    @BeforeEach
    void resetDatabase() throws Exception {
        jdbc.execute((java.sql.Connection connection) -> {
            try (var statement = connection.createStatement()) {
                statement.execute("SET FOREIGN_KEY_CHECKS = 0");
                for (String table : List.of("daily_counters", "password_reset_tokens", "audit_logs", "email_logs",
                        "reputation_logs", "feedbacks", "payouts", "receipts", "registrations", "events",
                        "categories", "users")) {
                    statement.execute("DELETE FROM " + table);
                }
                statement.execute("SET FOREIGN_KEY_CHECKS = 1");
            }
            return null;
        });
        clock.set(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        emails.reset();
        admin = user(UserRole.ADMIN);
        cashier = user(UserRole.CASHIER);
        staff = user(UserRole.CHECKIN);
        Category c = new Category();
        c.setName("Công nghệ " + SEQUENCE.incrementAndGet());
        c.setIsVisible(true);
        category = categories.save(c);
    }

    /** Chờ email nền của test vừa chạy ghi xong, để không lẫn sang dữ liệu của test sau. */
    @AfterEach
    void drainMailQueue() {
        ThreadPoolExecutor pool = mailExecutor.getThreadPoolExecutor();
        await().until(() -> pool.getQueue().isEmpty() && pool.getActiveCount() == 0);
    }

    User user(UserRole role) {
        int n = SEQUENCE.incrementAndGet();
        User u = new User();
        u.setFullName("Người dùng " + n);
        u.setEmail("user" + n + "@test.local");
        u.setPhone(String.format("09%08d", n));
        u.setPasswordHash(PASSWORD_HASH);
        u.setRole(role);
        u.setReputationPoint(0);
        u.setIsActive(true);
        return users.save(u);
    }

    User attendee() {
        return user(UserRole.ATTENDEE);
    }

    /** Sự kiện Published, bắt đầu sau 7 ngày, kéo dài 3 giờ. */
    Event event(long price, int capacity, Consumer<Event> customizer) {
        Instant start = clock.instant().plus(7, ChronoUnit.DAYS);
        Event e = new Event();
        e.setTitle("Sự kiện " + SEQUENCE.incrementAndGet());
        e.setCategory(category);
        e.setFormat(EventFormat.OFFLINE);
        e.setLocation("Hội trường A");
        e.setStartAt(start);
        e.setEndAt(start.plus(3, ChronoUnit.HOURS));
        e.setRegisterOpenAt(clock.instant().minus(1, ChronoUnit.DAYS));
        e.setRegisterCloseAt(start);
        e.setTicketPrice(price);
        e.setCapacity(capacity);
        e.setHoldHours(48);
        e.setWaitlistEnabled(true);
        e.setReminderEnabled(true);
        e.setReminderHours1(24);
        e.setSelfCancelEnabled(true);
        e.setSelfCancelBeforeHours(0);
        e.setCheckinOpenMinutes(60);
        e.setFeedbackEnabled(true);
        e.setNoshowPenaltyEnabled(price == 0);
        e.setStatus(EventStatus.PUBLISHED);
        customizer.accept(e);
        return events.save(e);
    }

    Event event(long price, int capacity) {
        return event(price, capacity, e -> { });
    }

    void goTo(Instant instant) {
        clock.set(instant);
    }

    void advance(Duration duration) {
        clock.advance(duration);
    }

    // ---- HTTP

    record Response(int status, JsonNode body) {
        String code() {
            return body.path("code").asText();
        }

        String message() {
            return body.path("message").asText();
        }

        JsonNode data() {
            return body.path("data");
        }

        String fieldError(String field) {
            for (JsonNode item : body.path("data").isArray() ? body.path("data") : body.path("data").path("errors")) {
                if (field.equals(item.path("field").asText())) {
                    return item.path("message").asText();
                }
            }
            return null;
        }

        Response ok() {
            assertThat(status).as("%s", body).isEqualTo(200);
            return this;
        }
    }

    Response call(MockHttpServletRequestBuilder request, User as, Object body) throws Exception {
        if (as != null) {
            request.header("Authorization", "Bearer " + jwt.generateToken(users.findById(as.getId()).orElseThrow()));
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON)
                    .content(body instanceof String s ? s : json.writeValueAsString(body));
        }
        MvcResult result = mvc.perform(request).andReturn();
        String content = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return new Response(result.getResponse().getStatus(),
                content.startsWith("{") ? json.readTree(content) : json.createObjectNode());
    }

    Response get(String path, User as) throws Exception {
        return call(MockMvcRequestBuilders.get("/api/v1" + path), as, null);
    }

    Response post(String path, User as, Object body) throws Exception {
        return call(MockMvcRequestBuilders.post("/api/v1" + path), as, body);
    }

    Response put(String path, User as, Object body) throws Exception {
        return call(MockMvcRequestBuilders.put("/api/v1" + path), as, body);
    }

    Response patch(String path, User as, Object body) throws Exception {
        return call(MockMvcRequestBuilders.patch("/api/v1" + path), as, body);
    }

    Response delete(String path, User as) throws Exception {
        return call(MockMvcRequestBuilders.delete("/api/v1" + path), as, null);
    }

    /** @return mã đăng ký */
    String register(User as, Event event) throws Exception {
        return post("/events/" + event.getId() + "/registrations", as, null).ok().data().path("code").asText();
    }

    Response pay(String code) throws Exception {
        return post("/cashier/registrations/" + code + "/confirm-payment", cashier, "{\"method\":\"CASH\"}");
    }

    void runJobs() throws Exception {
        assertThat(post("/admin/jobs/run", admin, null).ok().data().path("errors").asInt()).isZero();
    }

    String statusOf(String code) {
        return jdbc.queryForObject("SELECT status FROM registrations WHERE code = ?", String.class, code);
    }

    String eventStatus(Event event) {
        return jdbc.queryForObject("SELECT status FROM events WHERE id = ?", String.class, event.getId());
    }

    long count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }

    /** Chạy đồng thời: mọi luồng cùng chờ ở vạch xuất phát rồi mới gửi. */
    <T> List<T> concurrently(List<Callable<T>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<T>> futures = new ArrayList<>();
            for (Callable<T> task : tasks) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return task.call();
                }));
            }
            start.countDown();
            List<T> results = new ArrayList<>();
            for (Future<T> future : futures) {
                results.add(future.get());
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }
}

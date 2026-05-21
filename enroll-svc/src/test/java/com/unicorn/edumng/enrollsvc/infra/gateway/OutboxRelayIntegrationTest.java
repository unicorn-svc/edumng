package com.unicorn.edumng.enrollsvc.infra.gateway;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicorn.edumng.enrollsvc.infra.gateway.entity.OutboxEntity;
import com.unicorn.edumng.enrollsvc.infra.gateway.impl.OutboxRelayScheduler;
import com.unicorn.edumng.enrollsvc.infra.gateway.repository.OutboxJpaRepository;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.junit.jupiter.api.BeforeAll;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.ConfluentKafkaContainer;
import org.testcontainers.utility.DockerImageName;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Outbox Relay → Kafka 발행 통합 테스트
 *
 * <p>Testcontainers PostgreSQL + Kafka를 이용해 OutboxRelayScheduler가
 * READY 상태 Outbox 메시지를 실제 Kafka 토픽에 발행하는지 검증한다.</p>
 */
@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=" +
        "org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration," +
        "org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration," +
        "org.springframework.cloud.stream.config.BindingServiceConfiguration," +
        "org.springframework.cloud.stream.function.FunctionConfiguration," +
        "org.springframework.cloud.stream.binder.kafka.KafkaBinderConfiguration," +
        "org.springframework.cloud.stream.binder.kafka.streams.KafkaStreamsBinderSupportAutoConfiguration",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.default_schema=enroll_svc",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect",
        "spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect",
        "kafka.topic.prefix=edumng.",
        "outbox.relay.fixed-delay-ms=999999999",
        "outbox.relay.retry-delay-ms=999999999"
})
@Import(OutboxRelayIntegrationTest.KafkaTestConfig.class)
@Testcontainers
@DisplayName("OutboxRelayScheduler Kafka 통합 테스트")
class OutboxRelayIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
            DockerImageName.parse("postgres:16-alpine"))
            .withDatabaseName("enroll_svc")
            .withUsername("test")
            .withPassword("test");

    @BeforeAll
    static void createSchema() throws Exception {
        try (Connection conn = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE SCHEMA IF NOT EXISTS enroll_svc");
        }
    }

    @Container
    static ConfluentKafkaContainer kafka = new ConfluentKafkaContainer(
            DockerImageName.parse("confluentinc/cp-kafka:7.5.0"));

    @DynamicPropertySource
    static void registerProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> postgres.getJdbcUrl() + "?stringtype=unspecified");
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.jpa.properties.hibernate.dialect", () -> "org.hibernate.dialect.PostgreSQLDialect");
        registry.add("spring.jpa.database-platform", () -> "org.hibernate.dialect.PostgreSQLDialect");
        registry.add("kafka.bootstrap-servers", kafka::getBootstrapServers);
    }

    @TestConfiguration
    static class KafkaTestConfig {
        @Bean
        KafkaTemplate<String, String> kafkaTemplate(
                @org.springframework.beans.factory.annotation.Value("${kafka.bootstrap-servers:localhost:9092}")
                String bootstrapServers) {
            Map<String, Object> props = Map.of(
                    ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers,
                    ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                    ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                    ProducerConfig.ACKS_CONFIG, "all"
            );
            return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(props));
        }
    }

    @Autowired
    OutboxRelayScheduler outboxRelayScheduler;

    @Autowired
    OutboxJpaRepository outboxJpaRepository;

    @Autowired
    ObjectMapper objectMapper;

    private KafkaConsumer<String, String> consumer;

    @BeforeEach
    void setUpConsumer() {
        Map<String, Object> consumerProps = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "test-group-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class
        );
        consumer = new KafkaConsumer<>(consumerProps);
        consumer.subscribe(List.of("edumng.enrollment-submitted"));
    }

    @AfterEach
    void tearDown() {
        consumer.close();
        outboxJpaRepository.deleteAll();
    }

    @Test
    @DisplayName("READY 상태 Outbox 메시지가 Kafka 토픽에 발행된다")
    void relay_ready_outbox_publishes_to_kafka() throws Exception {
        // given: READY 상태의 Outbox 엔트리 저장
        String aggregateId = "enr_test_" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> payload = Map.of(
                "enrollmentId", aggregateId,
                "courseId", "crs_abc123",
                "studentId", "stu_xyz789",
                "status", "RESERVED"
        );
        OutboxEntity outbox = OutboxEntity.builder()
                .outboxId(UUID.randomUUID().toString())
                .eventType("EnrollmentSubmitted")
                .aggregateId(aggregateId)
                .payloadJson(payload)
                .status("READY")
                .retryCount(0)
                .correlationId(UUID.randomUUID().toString())
                .createdAt(Instant.now())
                .build();
        outboxJpaRepository.save(outbox);

        // when: 스케줄러 수동 실행
        outboxRelayScheduler.relayReadyMessages();

        // then: Kafka 토픽에서 메시지 수신 확인
        List<ConsumerRecord<String, String>> received = new ArrayList<>();
        long deadline = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < deadline && received.isEmpty()) {
            ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
            records.forEach(received::add);
        }

        assertThat(received).hasSize(1);
        assertThat(received.get(0).key()).isEqualTo(aggregateId);
        assertThat(received.get(0).value()).satisfiesAnyOf(
                v -> assertThat(v).contains("EnrollmentSubmitted"),
                v -> assertThat(v).contains(aggregateId)
        );

        // Outbox 상태가 PUBLISHED로 변경됐는지 확인
        OutboxEntity updated = outboxJpaRepository.findById(outbox.getOutboxId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo("PUBLISHED");
    }

    @Test
    @DisplayName("Outbox 메시지가 없으면 Kafka에 아무것도 발행하지 않는다")
    void relay_empty_outbox_publishes_nothing() {
        // given: 빈 outbox
        outboxJpaRepository.deleteAll();

        // when
        outboxRelayScheduler.relayReadyMessages();

        // then: 메시지 없음
        ConsumerRecords<String, String> records = consumer.poll(Duration.ofSeconds(2));
        assertThat(records.count()).isZero();
    }
}

package com.search.sync.vectorization;

import com.search.sync.config.FieldConfigService;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test for Kafka-based vectorization flow.
 *
 * Run with: mvn test -Dtest=VectorizationIntegrationTest -Dkafka.enabled=true
 * Requires: Docker running on the host
 */
@Testcontainers
@EnabledIfSystemProperty(named = "kafka.enabled", matches = "true")
class VectorizationIntegrationTest {

    @Container
    private static final KafkaContainer KAFKA = new KafkaContainer(
        DockerImageName.parse("confluentinc/cp-kafka:7.5.0")
    );

    @Test
    void vectorizationTask_shouldRoundTripThroughKafka() throws Exception {
        // Given
        String topic = "vector-tasks-test";

        // Create topic
        KAFKA.execInContainer("kafka-topics", "--bootstrap-server",
            "localhost:9093", "--create", "--topic", topic, "--partitions", "1");

        VectorizationTask originalTask = new VectorizationTask(
            "product",
            "test-doc-123",
            List.of("title", "description"),
            "combined_vector",
            Map.of("title", "Test Product", "description", "A great product")
        );

        // Setup producer
        Properties producerProps = new Properties();
        producerProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        producerProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        producerProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());

        try (KafkaProducer<String, String> producer = new KafkaProducer<>(producerProps)) {
            // Serialize and send task
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            String json = mapper.writeValueAsString(originalTask);

            ProducerRecord<String, String> record = new ProducerRecord<>(topic, "test-doc-123", json);
            producer.send(record).get(); // Wait for send to complete
        }

        // Setup consumer
        Properties consumerProps = new Properties();
        consumerProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        consumerProps.put(ConsumerConfig.GROUP_ID_CONFIG, "test-group");
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(consumerProps)) {
            consumer.subscribe(List.of(topic));

            // Poll for the message
            var records = consumer.poll(Duration.ofSeconds(10));

            assertThat(records).isNotEmpty();
            assertThat(records.count()).isGreaterThanOrEqualTo(1);

            var record = records.iterator().next();
            String receivedJson = record.value();

            // Deserialize and verify
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            VectorizationTask deserializedTask = mapper.readValue(receivedJson, VectorizationTask.class);

            assertThat(deserializedTask.getIndexName()).isEqualTo(originalTask.getIndexName());
            assertThat(deserializedTask.getDocumentId()).isEqualTo(originalTask.getDocumentId());
            assertThat(deserializedTask.getTargetField()).isEqualTo(originalTask.getTargetField());
            assertThat(deserializedTask.getSourceFields()).isEqualTo(originalTask.getSourceFields());
        }
    }

    @Test
    void kafkaContainer_shouldBeRunning() {
        assertThat(KAFKA.isRunning()).isTrue();
        assertThat(KAFKA.getBootstrapServers()).isNotEmpty();
    }
}

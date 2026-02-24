package com.search.sync.vectorization;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Kafka producer for vectorization tasks
 *
 * Sends vectorization tasks to a Kafka topic for durable processing.
 * Enables horizontal scaling and fault tolerance.
 */
@Component
@ConditionalOnProperty(name = "vectorization.kafka.enabled", havingValue = "true", matchIfMissing = false)
public class KafkaVectorizationProducer {

    private static final Logger log = LoggerFactory.getLogger(KafkaVectorizationProducer.class);

    @Value("${kafka.bootstrap.servers:localhost:9092}")
    private String bootstrapServers;

    @Value("${kafka.topic.vectorization:vector-tasks}")
    private String topic;

    private Producer<String, String> producer;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private final AtomicLong sentCount = new AtomicLong(0);
    private final AtomicLong errorCount = new AtomicLong(0);

    /**
     * Initialize the Kafka producer
     */
    @jakarta.annotation.PostConstruct
    public void init() {
        try {
            Properties props = createProducerProperties();
            this.producer = new KafkaProducer<>(props);
            log.info("Kafka vectorization producer initialized: topic={}, servers={}", topic, bootstrapServers);
        } catch (Exception e) {
            log.error("Failed to initialize Kafka vectorization producer", e);
        }
    }

    /**
     * Send a vectorization task to Kafka
     *
     * @param task the vectorization task
     * @return true if sent successfully
     */
    public boolean send(VectorizationTask task) {
        if (producer == null) {
            log.warn("Kafka producer not initialized, task not sent");
            return false;
        }

        try {
            // Serialize task to JSON
            String json = objectMapper.writeValueAsString(task);

            // Create record with document ID as key for ordering
            ProducerRecord<String, String> record = new ProducerRecord<>(
                    topic,
                    task.getDocumentId(),
                    json
            );

            // Send asynchronously (fire and forget for performance)
            producer.send(record, (metadata, exception) -> {
                if (exception != null) {
                    errorCount.incrementAndGet();
                    log.error("Failed to send vectorization task: {}", task, exception);
                } else {
                    sentCount.incrementAndGet();
                    log.debug("Sent vectorization task: topic={}, partition={}, offset={}",
                            metadata.topic(), metadata.partition(), metadata.offset());
                }
            });

            return true;

        } catch (Exception e) {
            errorCount.incrementAndGet();
            log.error("Error serializing vectorization task: {}", task, e);
            return false;
        }
    }

    /**
     * Flush any pending records
     */
    public void flush() {
        if (producer != null) {
            producer.flush();
        }
    }

    /**
     * Close the producer
     */
    @PreDestroy
    public void close() {
        if (producer != null) {
            try {
                producer.flush();
                producer.close();
                log.info("Kafka vectorization producer closed. Stats: sent={}, errors={}",
                        sentCount.get(), errorCount.get());
            } catch (Exception e) {
                log.error("Error closing Kafka producer", e);
            }
        }
    }

    /**
     * Get sent count
     */
    public long getSentCount() {
        return sentCount.get();
    }

    /**
     * Get error count
     */
    public long getErrorCount() {
        return errorCount.get();
    }

    /**
     * Create producer properties
     */
    private Properties createProducerProperties() {
        Properties props = new Properties();

        // Basic configuration
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ProducerConfig.ACKS_CONFIG, "1");  // Wait for leader acknowledgement
        props.put(ProducerConfig.RETRIES_CONFIG, "3");
        props.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION, "1");

        // Serialization
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());

        // Reliability
        props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, "true");
        props.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, "30000");
        props.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, "10000");

        // Performance tuning
        props.put(ProducerConfig.BATCH_SIZE_CONFIG, "16384");
        props.put(ProducerConfig.LINGER_MS_CONFIG, "10");
        props.put(ProducerConfig.BUFFER_MEMORY_CONFIG, "33554432");
        props.put(ProducerConfig.COMPRESSION_TYPE_CONFIG, "snappy");

        return props;
    }
}

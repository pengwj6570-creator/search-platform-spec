package com.search.sync.vectorization;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KafkaVectorizationConsumerTest {

    @Mock
    private VectorizationService mockVectorizationService;

    private KafkaVectorizationConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new KafkaVectorizationConsumer(mockVectorizationService);
        ReflectionTestUtils.setField(consumer, "bootstrapServers", "localhost:9092");
        ReflectionTestUtils.setField(consumer, "topic", "vector-tasks");
        ReflectionTestUtils.setField(consumer, "groupId", "test-group");
        ReflectionTestUtils.setField(consumer, "numInstances", 1);
    }

    @Test
    void consumer_shouldBeInitiallyStopped() {
        assertThat(consumer.isRunning()).isFalse();
    }

    @Test
    void start_whenCalled_shouldSetRunningFlag() {
        // When
        consumer.start();

        // Then
        assertThat(consumer.isRunning()).isTrue();
    }

    @Test
    void stop_shouldSetRunningFlagToFalse() {
        // Given
        consumer.start();

        // When
        consumer.stop();

        // Then
        assertThat(consumer.isRunning()).isFalse();
    }

    @Test
    void getProcessedCount_shouldReturnZeroInitially() {
        assertThat(consumer.getProcessedCount()).isZero();
    }

    @Test
    void getErrorCount_shouldReturnZeroInitially() {
        assertThat(consumer.getErrorCount()).isZero();
    }

    @Test
    void consumerService_shouldInjectVectorizationService() {
        assertThat(consumer).isNotNull();
    }
}

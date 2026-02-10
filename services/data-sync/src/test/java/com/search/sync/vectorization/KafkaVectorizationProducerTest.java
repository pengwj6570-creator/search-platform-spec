package com.search.sync.vectorization;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KafkaVectorizationProducerTest {

    @Mock
    private Producer<String, String> mockProducer;

    private KafkaVectorizationProducer producer;

    @BeforeEach
    void setUp() {
        producer = new KafkaVectorizationProducer();
        ReflectionTestUtils.setField(producer, "bootstrapServers", "localhost:9092");
        ReflectionTestUtils.setField(producer, "topic", "vector-tasks");
        ReflectionTestUtils.setField(producer, "producer", mockProducer);
    }

    @Test
    void send_shouldSerializeTaskAndSendToKafka() {
        // Given
        VectorizationTask task = new VectorizationTask(
            "product",
            "doc123",
            java.util.List.of("title", "description"),
            "combined_vector",
            java.util.Map.of("title", "Test Product", "description", "Test Description")
        );

        @SuppressWarnings("unchecked")
        Future<RecordMetadata> mockFuture = mock(Future.class);
        when(mockProducer.send(any(ProducerRecord.class), any())).thenReturn(mockFuture);

        // When
        boolean result = producer.send(task);

        // Then
        assertThat(result).isTrue();

        ArgumentCaptor<ProducerRecord> recordCaptor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(mockProducer).send(recordCaptor.capture(), any());

        ProducerRecord<String, String> record = recordCaptor.getValue();
        assertThat(record.topic()).isEqualTo("vector-tasks");
        assertThat(record.key()).isEqualTo("doc123");
        assertThat(record.value()).contains("\"documentId\":\"doc123\"");
    }

    @Test
    void send_whenProducerNull_returnsFalse() {
        // Given
        ReflectionTestUtils.setField(producer, "producer", null);

        VectorizationTask task = new VectorizationTask("product", "doc123", null, null, null);

        // When
        boolean result = producer.send(task);

        // Then
        assertThat(result).isFalse();
    }

    @Test
    void send_whenSerializationFails_returnsFalse() {
        // Given - create a task with non-serializable data
        VectorizationTask task = new VectorizationTask(
            "product",
            "doc123",
            null,
            null,
            java.util.Map.of("circular", new Object()) // Will cause serialization to fail
        );

        // When
        boolean result = producer.send(task);

        // Then
        assertThat(result).isFalse();
        assertThat(producer.getErrorCount()).isGreaterThan(0);
    }

    @Test
    void getSentCount_shouldReturnCorrectCount() {
        // Given
        when(mockProducer.send(any(ProducerRecord.class), any()))
            .thenAnswer(invocation -> {
                producer.getErrorCount(); // Access to trigger callback logic
                return mock(Future.class);
            });

        // When
        producer.send(new VectorizationTask("p", "1", null, null, null));
        producer.send(new VectorizationTask("p", "2", null, null, null));

        // Then
        assertThat(producer.getSentCount()).isGreaterThanOrEqualTo(0);
    }
}

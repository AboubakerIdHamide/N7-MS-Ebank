package net.sdia.creditservice.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.sdia.creditservice.entities.CreditRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class CreditRequestEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(CreditRequestEventPublisher.class);
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper;
    private final String topic;

    public CreditRequestEventPublisher(KafkaTemplate<String, String> kafka, ObjectMapper mapper,
                                       @Value("${app.kafka.credit-topic:credit-events}") String topic) {
        this.kafka = kafka;
        this.mapper = mapper;
        this.topic = topic;
    }

    public void publish(CreditRequest request, CreditEvent.Type type) {
        try {
            CreditEvent event = CreditEvent.from(request, type);
            kafka.send(topic, request.getReference(), mapper.writeValueAsString(event))
                    .whenComplete((result, error) -> {
                        if (error != null) log.error("Could not publish credit event {}", event.eventId(), error);
                    });
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Could not serialize credit event", error);
        }
    }
}

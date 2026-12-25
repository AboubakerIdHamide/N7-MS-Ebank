package net.sdia.notificationservice.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.sdia.notificationservice.services.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class CreditEventConsumer {
    private final ObjectMapper mapper;
    private final NotificationService notifications;

    public CreditEventConsumer(ObjectMapper mapper, NotificationService notifications) {
        this.mapper = mapper;
        this.notifications = notifications;
    }

    @KafkaListener(topics = "${app.kafka.credit-topic:credit-events}")
    public void consume(String json) throws JsonProcessingException {
        notifications.consume(mapper.readValue(json, CreditEvent.class));
    }
}

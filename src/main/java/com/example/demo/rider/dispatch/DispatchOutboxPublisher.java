
package com.example.demo.rider.dispatch;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DispatchOutboxPublisher {

    private final DispatchOutboxRepository outboxRepository;
    private final RabbitTemplate rabbitTemplate;

    public DispatchOutboxPublisher(
            DispatchOutboxRepository outboxRepository,
            RabbitTemplate rabbitTemplate
    ) {
        this.outboxRepository = outboxRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelay = 3000)
    @Transactional
    public void publishPendingEvents() {

        List<DispatchOutboxEvent> events =
                outboxRepository.findByStatusOrderByCreatedAtAsc("PENDING");

        for (DispatchOutboxEvent event : events) {
            try {
                rabbitTemplate.convertAndSend(
                        DispatchRabbitMQConfig.DISPATCH_EXCHANGE,
                        DispatchRabbitMQConfig.DISPATCH_ROUTING_KEY,
                        event.getOrderId()
                );

                event.setStatus("PUBLISHED");
                event.setPublishedAt(LocalDateTime.now());
                event.setLastError(null);

                outboxRepository.save(event);

            } catch (Exception exception) {
                event.setLastError(exception.getMessage());
                outboxRepository.save(event);
            }
        }
    }
}


package com.example.demo.rider.dispatch;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class DispatchMessageListener {

    private final DispatchQueueService dispatchQueueService;
    private final DispatchAssignmentService dispatchAssignmentService;

    public DispatchMessageListener(
            DispatchQueueService dispatchQueueService,
            DispatchAssignmentService dispatchAssignmentService
    ) {
        this.dispatchQueueService = dispatchQueueService;
        this.dispatchAssignmentService = dispatchAssignmentService;
    }

    @RabbitListener(
            queues = DispatchRabbitMQConfig.DISPATCH_QUEUE
    )
    public void receiveDispatchMessage(Long orderId) {

        dispatchQueueService.enqueueOrder(orderId);

        dispatchAssignmentService.assignRider(orderId);
    }
}

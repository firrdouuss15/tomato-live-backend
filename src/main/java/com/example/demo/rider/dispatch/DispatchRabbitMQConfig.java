
package com.example.demo.rider.dispatch;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DispatchRabbitMQConfig {

    public static final String DISPATCH_QUEUE = "dispatch.queue";
    public static final String DISPATCH_EXCHANGE = "dispatch.exchange";
    public static final String DISPATCH_ROUTING_KEY = "dispatch.order.placed";

    @Bean
    public DirectExchange dispatchExchange() {
        return new DirectExchange(DISPATCH_EXCHANGE);
    }

    @Bean
    public Queue dispatchQueue() {
        return QueueBuilder.durable(DISPATCH_QUEUE).build();
    }

    @Bean
    public Binding dispatchBinding(
            Queue dispatchQueue,
            DirectExchange dispatchExchange
    ) {
        return BindingBuilder
                .bind(dispatchQueue)
                .to(dispatchExchange)
                .with(DISPATCH_ROUTING_KEY);
    }
}

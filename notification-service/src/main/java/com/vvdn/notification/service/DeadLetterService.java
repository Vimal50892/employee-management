package com.vvdn.notification.service;

import com.vvdn.notification.config.RabbitConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.support.DefaultMessagePropertiesConverter;
import org.springframework.stereotype.Service;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@RequiredArgsConstructor
public class DeadLetterService {
    private final RabbitTemplate rabbit;
    private final DefaultMessagePropertiesConverter converter = new DefaultMessagePropertiesConverter();

    public int replay(int limit) {
        return rabbit.execute(channel -> {
            // Bound the batch so immediately dead-lettered messages don't extend it.
            int batch = (int) Math.min(limit, channel.messageCount(RabbitConfig.DLQ));
            int replayed = 0;
            while (replayed < batch) {
                var delivery = channel.basicGet(RabbitConfig.DLQ, false);
                if (delivery == null) break;
                var envelope = delivery.getEnvelope();
                long tag = envelope.getDeliveryTag();
                try {
                    var properties = converter.toMessageProperties(delivery.getProps(), envelope, "UTF-8");
                    // A fresh attempt must not trigger Spring's fatal x-death discard rule.
                    properties.getHeaders().remove("x-death");
                    publish(new Message(delivery.getBody(), properties));
                } catch (RuntimeException failure) {
                    channel.basicNack(tag, false, true);
                    throw failure;
                }
                channel.basicAck(tag, false);
                replayed++;
            }
            return replayed;
        });
    }

    private void publish(Message message) {
        var correlation = new CorrelationData();
        rabbit.send(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, message, correlation);
        try {
            var confirm = correlation.getFuture().get(5, TimeUnit.SECONDS);
            if (!confirm.ack() || correlation.getReturned() != null) {
                throw new AmqpException("Replay rejected or unroutable");
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AmqpException("Replay interrupted", ex);
        } catch (ExecutionException | TimeoutException ex) {
            throw new AmqpException("Replay confirmation failed", ex);
        }
    }
}

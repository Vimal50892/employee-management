package com.vvdn.notification.config;

import jakarta.validation.ConstraintViolationException;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConversionException;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.rabbitmq.autoconfigure.RabbitListenerRetrySettingsCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailParseException;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;

@Configuration
public class RabbitConfig {
    public final static String EXCHANGE="employee.events";
    public final static String ROUTING_KEY="employee.created";
    public final static String QUEUE="notification.employee-created";
    public final static String DLX="employee.events.dlx";
    public final static String DLQ="notification.employee-created.dlq";

    @Bean
    RabbitListenerRetrySettingsCustomizer retryCustomizer() {
        return settings -> settings.setExceptionExcludes(List.of(
                ConstraintViolationException.class, MailAuthenticationException.class,
                MailParseException.class, MessageConversionException.class));
    }

    @Bean
    TopicExchange employeeEventsExchange(){
        return new TopicExchange(EXCHANGE,true,false);
    }

    @Bean
    Queue employeeCreatedQueue(){
        return QueueBuilder.durable(QUEUE)
                .deadLetterExchange(DLX)
                .deadLetterRoutingKey(DLQ)
                .build();
    }

    @Bean
    Binding employeeCreatedBinding(TopicExchange employeeEventsExchange,Queue employeeCreatedQueue){
        return BindingBuilder.bind(employeeCreatedQueue)
                .to(employeeEventsExchange)
                .with(ROUTING_KEY);
    }

    @Bean
    MessageConverter jsonMessageConverter(JsonMapper jsonMapper){
        return new JacksonJsonMessageConverter(jsonMapper);
    }

    @Bean
    DirectExchange deadLetterExchange(){
        return new DirectExchange(DLX,true,false);
    }

    @Bean
    Queue deadLetterQueue(){
        return QueueBuilder.durable(DLQ).build();
    }

    @Bean
    Binding deadLetterBinding(DirectExchange deadLetterExchange,Queue deadLetterQueue){
        return BindingBuilder.bind(deadLetterQueue).to(deadLetterExchange).with(DLQ);
    }
}

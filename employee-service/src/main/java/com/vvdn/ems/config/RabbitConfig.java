package com.vvdn.ems.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class RabbitConfig {

    public final static String EXCHANGE="employee.events";
    public static final String EMPLOYEE_CREATED_KEY="employee.created";

    @Bean
    TopicExchange employeeEventsExchange(){
        return new TopicExchange(EXCHANGE,true,false);
    }

    @Bean
    MessageConverter jsonMessageConverter(JsonMapper jsonMapper){
        return new JacksonJsonMessageConverter(jsonMapper);
    }
}

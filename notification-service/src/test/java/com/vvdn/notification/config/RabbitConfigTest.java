package com.vvdn.notification.config;

import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.support.ListenerExecutionFailedException;
import org.springframework.amqp.support.converter.MessageConversionException;
import org.springframework.boot.retry.RetryPolicySettings;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailParseException;
import org.springframework.mail.MailSendException;

import java.net.SocketTimeoutException;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RabbitConfigTest {
    @Test
    void classifiesWrappedListenerFailures() {
        var settings = new RetryPolicySettings();
        new RabbitConfig().retryCustomizer().customize(settings);
        var policy = settings.createRetryPolicy();
        assertThat(policy.shouldRetry(wrapped(new ConstraintViolationException(Set.of())))).isFalse();
        assertThat(policy.shouldRetry(wrapped(new MailAuthenticationException("credentials")))).isFalse();
        assertThat(policy.shouldRetry(wrapped(new MailParseException("mail")))).isFalse();
        assertThat(policy.shouldRetry(wrapped(new MessageConversionException("json")))).isFalse();
        assertThat(policy.shouldRetry(wrapped(new MailSendException("smtp", new SocketTimeoutException())))).isTrue();
        assertThat(policy.shouldRetry(wrapped(new TransientDataAccessResourceException("db")))).isTrue();
    }

    private Exception wrapped(Exception cause) {
        return new ListenerExecutionFailedException("listener failed", cause);
    }
}

package com.flowforge.worker.handlers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowforge.job.Job;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EmailJobHandlerTest {

    @SuppressWarnings("unchecked")
    private EmailJobHandler createHandler(JavaMailSender mailSender) {
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(mailSender);
        EmailJobHandler handler = new EmailJobHandler(new ObjectMapper(), provider);
        ReflectionTestUtils.setField(handler, "configuredProvider", "");
        ReflectionTestUtils.setField(handler, "fromAddress", "FlowForge <noreply@flowforge.local>");
        ReflectionTestUtils.setField(handler, "resendApiKey", "");
        ReflectionTestUtils.setField(handler, "smtpHost", "");
        return handler;
    }

    @Test
    void defaultsToSimulatedWhenUnconfigured() throws Exception {
        EmailJobHandler handler = createHandler(null);
        Job job = new Job();
        job.setType("email");
        job.setPayload("{\"to\":\"dev@example.com\",\"subject\":\"Hi\",\"body\":\"Test\"}");

        assertEquals("simulated", handler.resolveProvider());
        String result = handler.handle(job);
        assertTrue(result.contains("SENT_SIMULATED"));
    }

    @Test
    void usesSmtpWhenHostConfigured() throws Exception {
        JavaMailSender sender = mock(JavaMailSender.class);
        EmailJobHandler handler = createHandler(sender);
        ReflectionTestUtils.setField(handler, "smtpHost", "smtp.gmail.com");

        Job job = new Job();
        job.setType("email");
        job.setPayload("{\"to\":\"user@example.com\",\"subject\":\"Hello\",\"body\":\"Real email\"}");

        assertEquals("smtp", handler.resolveProvider());
        String result = handler.handle(job);
        assertTrue(result.contains("SENT_SMTP"));
        verify(sender).send(any(SimpleMailMessage.class));
    }

    @Test
    void prefersResendWhenApiKeyConfigured() {
        EmailJobHandler handler = createHandler(null);
        ReflectionTestUtils.setField(handler, "resendApiKey", "re_test_123");
        ReflectionTestUtils.setField(handler, "smtpHost", "smtp.gmail.com");

        assertEquals("resend", handler.resolveProvider());
    }

    @Test
    void rejectsInvalidRecipient() {
        EmailJobHandler handler = createHandler(null);
        Job job = new Job();
        job.setType("email");
        job.setPayload("{\"to\":\"not-an-email\"}");

        assertThrows(IllegalArgumentException.class, () -> handler.handle(job));
    }
}

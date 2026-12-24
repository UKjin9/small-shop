package com.example.shop.notification;

import com.example.shop.notification.domain.Sale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.mail.MailProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// 실제 전송은 하지 않는다. 한 개의 작업 스레드에서 이벤트와 검사 작업의 순서를 보장한다.
@SpringBootTest(properties = {
        "spring.mail.username=shop@example.org", "spring.mail.password=unused",
        "spring.task.execution.pool.core-size=1", "spring.task.execution.pool.max-size=1"
})
class MailEventTest {
    @TestConfiguration
    @EnableConfigurationProperties(MailProperties.class)
    static class TestMailConfig {}

    @MockitoBean JavaMailSender sender;
    @Autowired TransactionTemplate transaction;
    @Autowired ApplicationEventPublisher events;
    @Autowired ThreadPoolTaskExecutor executor;

    @Test
    void sendsOnlyAfterCommitOnAnotherThread() throws Exception {
        var worker = new CompletableFuture<Thread>();
        doAnswer(call -> {
            worker.complete(Thread.currentThread());
            return null;
        }).when(sender).send(any(SimpleMailMessage.class));

        transaction.executeWithoutResult(status -> {
            events.publishEvent(new Sale("seller@example.org", "주문 완료"));
            verifyNoInteractions(sender);
        });
        assertNotSame(Thread.currentThread(), worker.get(5, TimeUnit.SECONDS));
        verify(sender).send(argThat((SimpleMailMessage message) ->
                "seller@example.org".equals(message.getTo()[0]) && "주문 완료".equals(message.getText())));
    }

    @Test
    void rollbackNeverSchedulesMail() throws Exception {
        transaction.executeWithoutResult(status -> {
            events.publishEvent(new Sale("seller@example.org", "취소된 주문"));
            status.setRollbackOnly();
        });
        executor.submit(() -> {}).get(5, TimeUnit.SECONDS);
        verifyNoInteractions(sender);
    }
}

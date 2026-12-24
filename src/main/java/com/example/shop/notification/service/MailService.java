package com.example.shop.notification.service;

import lombok.RequiredArgsConstructor;
import com.example.shop.notification.mapper.NotificationMapper.Sale;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.mail.MailProperties;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Service
@EnableAsync
@RequiredArgsConstructor
public class MailService {
    private final JavaMailSender sender;
    private final MailProperties properties;
    private boolean configured;

    @jakarta.annotation.PostConstruct
    void checkMailSettings() {
        // 네이버 SMTP 인증에 사용하는 계정을 발신 주소로 사용한다.
        String from = properties.getUsername();
        this.configured = from != null && !from.isBlank()
                && properties.getPassword() != null && !properties.getPassword().isBlank();
        if (!configured) {
            log.warn("네이버 메일 설정이 비어 있어 발송을 건너뜁니다. config/naver.properties를 확인하세요.");
        }
    }

    // 주문이 커밋되면 별도 스레드에서 판매자에게 메일을 보낸다. 롤백된 주문은 발송하지 않는다.
    @Async
    @TransactionalEventListener
    public void sendSale(Sale sale) {
        if (!configured) return;
        var mail = new SimpleMailMessage();
        mail.setFrom(properties.getUsername());
        mail.setTo(sale.getEmail());
        mail.setSubject("[작은상점] 상품이 판매되었습니다.");
        mail.setText(sale.getMessage());
        try {
            // SMTP 서버에 메일을 전달한다. 발송에 실패하면 기록을 남기고 완료된 주문은 유지한다.
            sender.send(mail);
        } catch (RuntimeException e) {
            log.warn("판매 메일 발송 실패: {}", e.getClass().getSimpleName());
        }
    }
}

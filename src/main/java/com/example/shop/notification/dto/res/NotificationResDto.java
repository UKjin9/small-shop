package com.example.shop.notification.dto.res;

import com.example.shop.notification.domain.Notice;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class NotificationResDto {
    private final long id;
    private final String message;
    private final String time;

    public static NotificationResDto from(Notice notice) {
        return new NotificationResDto(notice.getId(), notice.getMessage(), notice.getTime());
    }
}

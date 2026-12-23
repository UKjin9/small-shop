package com.example.shop.mapper.notification;

import lombok.Value;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

// 메서드 이름은 NotificationMapper.xml의 id와 연결된다. @Param은 SQL에서 사용할 인자 이름을 지정한다.
@Mapper
public interface NotificationMapper {
    @Value
    class Sale {
        String email;
        String message;
    }

    @Value
    class Notice {
        long id;
        String message;
        String time;
    }

    List<Sale> createForOrder(@Param("orderId") long orderId);
    List<Notice> recent(@Param("loginId") String loginId);
}

package com.example.shop.notification.mapper;

import com.example.shop.notification.domain.Notice;
import com.example.shop.notification.domain.Sale;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface NotificationMapper {
    List<Sale> createForOrder(@Param("orderId") long orderId);

    List<Notice> recent(@Param("memberId") long memberId);
}

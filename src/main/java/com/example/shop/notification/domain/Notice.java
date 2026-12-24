package com.example.shop.notification.domain;

import lombok.Value;

@Value
public class Notice {
    long id;
    String message;
    String time;
}

package com.harrydev.ticket_management_backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils; //Cung cấp tiện ích tạo Map cấu hình theo cách thư viện Cloudinary hỗ trợ.

@Configuration 
public class CloudinaryConfig {
    @Bean
    public Cloudinary cloudinary(
            @Value("${cloudinary.cloud-name}") String cloudName,
            @Value("${cloudinary.api-key}") String apiKey,
            @Value("${cloudinary.api-secret}") String apiSecret) {

        return new Cloudinary(ObjectUtils.asMap( //Tạo một Map chứa các cặp khóa – giá trị để làm cấu hình cho Cloudinary SDK.
                "cloud_name", cloudName,
                "api_key", apiKey,
                "api_secret", apiSecret,
                "secure", true // giúp URL media được tạo bằng HTTPS.
        )); //VD: https://res.cloudinary.com/your-cloud-name/image/upload/event.jpg
    }
}

package com.trading.notificationservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class NotificationService {

    @KafkaListener(topics = "order.executed")
    public void consumeOrderExecutedEvent(@Payload Map<String, Object> payload){
        try{
            String userId = (String) payload.get("userId");
            String type = (String) payload.get("type");
            String symbol = (String) payload.get("symbol");
            Object quantity = payload.get("quantity");
            Object price = payload.get("price");
            Object totalAmount = payload.get("totalAmount");

            sendNotification(
                    userId,
                    "BUY".equals(type) ? "Order Executed - BUY"
                            : "Order Executed - SELL",
                    String.format(
                            "%s %s shares of %s at %s. Total Amount: %s",
                            type, quantity, symbol, price, totalAmount
                    )
            );

        }catch (Exception e){
            log.error("Error processing order executed event: {}", e.getMessage());
        }
    }


    @KafkaListener(topics = "order.failed")
    public void consumeOrderFailedEvent(@Payload Map<String, Object> payload){
        try{
            String userId = (String) payload.get("userId");
            String symbol = (String) payload.get("symbol");
            String reason = (String) payload.get("failureReason");
            String type = (String) payload.get("type");

            sendNotification(
                    userId,
                    "BUY".equals(type) ? "Order Failed - BUY"
                            : "Order Failed - SELL",
                    String.format(
                            "Your %s order for %s has failed. Reason: %s",
                            type, symbol, reason
                    )
            );

        }catch (Exception e){
            log.error("Error processing order failed event: {}", e.getMessage());
        }
    }

    @KafkaListener(topics = "user.registered")
    public void consumeUserRegistrationEvent(@Payload Map<String, Object> payload) {
        try{
            String userId = (String) payload.get("userId");
            String email = (String) payload.get("email");
            String firstName = (String) payload.get("firstName");
            String lastName = (String) payload.get("lastName");
            Object walletBalance = payload.get("walletBalance");

            sendNotification(
                    userId,
                    "Welcome to Trading Platform",
                    String.format(
                            "Hello %s %s, welcome to our trading platform! We're excited to have you on board." +
                                    " Your registered email is: %s and %s amount add to your wallet balance.",
                            firstName, lastName,email,walletBalance
                    )
            );
        }catch (Exception e){
            log.error("Error processing user registration event: {}", e.getMessage());
        }
    }

    private void sendNotification(String userId, String title, String message){
        log.info("----------------------------------------------------------------------");
        log.info("Notification Sent to User");
        log.info("UserId: {}", userId);
        log.info("Subject: {}", title);
        log.info("Message: {}", message);
        log.info("----------------------------------------------------------------------");
    }
}

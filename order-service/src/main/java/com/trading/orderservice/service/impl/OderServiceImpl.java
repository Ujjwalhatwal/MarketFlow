package com.trading.orderservice.service.impl;

import com.trading.orderservice.client.MarketDataClient;
import com.trading.orderservice.client.UserServiceClient;
import com.trading.orderservice.dtos.OrderRequest;
import com.trading.orderservice.entity.Order;
import com.trading.orderservice.entity.enums.OrderStatus;
import com.trading.orderservice.entity.enums.OrderType;
import com.trading.orderservice.repository.OrderRepository;
import com.trading.orderservice.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class OderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final MarketDataClient marketDataClient;
    private final UserServiceClient userServiceClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private final static String ORDER_EXECUTED_TOPIC = "order.executed";
    private final static String ORDER_FAILED_TOPIC = "order.failed";

    /**
     * Place a BUY or SELL order.
     *
     * FLOW :
     *  1. Get current price from Market
     *  2. Calculate total amount
     *  3. Execute
     *  4. Publish order event to Kafka
     * @param request
     * @return
     */
    @Override
    public Order placeOrder(OrderRequest request) {
        log.info("Placing {} order: {} x {} for user: {}",
                request.getType(), request.getQuantity(),
                request.getSymbol(), request.getUserId());

        // Step 1 : get current price from market data service
        Map<String, Object> priceData = marketDataClient.getStockPrice(request.getSymbol());
        BigDecimal currentPrice = new BigDecimal(
                priceData.get("price").toString());

        // Step 2 : calculate total amount
        BigDecimal totalAmount = currentPrice.multiply(
                BigDecimal.valueOf(request.getQuantity()));

        // step 3 : execute order
        Order order = new Order();
        order.setUserId(request.getUserId());
        order.setSymbol(request.getSymbol());
        order.setType(request.getType());
        order.setQuantity(request.getQuantity());
        order.setPrice(currentPrice);
        order.setTotalAmount(totalAmount);
        order.setStatus(OrderStatus.PENDING);

        Order savedOrder = orderRepository.save(order);
        log.info("Order placed successfully: {}", savedOrder.getId());

        try{

            if(request.getType() == OrderType.BUY){
                // deduct funds from user account

                Map<String,Object> response = userServiceClient.deductFunds(
                        request.getUserId(), totalAmount);
                log.info("Funds deducted from user account: {}", response);
            }else{
                // credit funds to user account
                Map<String,Object> response = userServiceClient.creditFunds(
                        request.getUserId(), totalAmount);
                log.info("Funds credited to user account: {}", response);
            }

            savedOrder.setStatus(OrderStatus.EXECUTED);
            savedOrder.setExecutedAt(LocalDateTime.now());

            orderRepository.save(savedOrder);
            log.info("Order executed successfully: {}", savedOrder.getId());

            // publish order event to Kafka
            publishOrderEvent(ORDER_EXECUTED_TOPIC, savedOrder, null);

        }catch (Exception e){
            savedOrder.setStatus(OrderStatus.FAILED);
            savedOrder.setFailureReason("Failure : " + e.getMessage().substring(0, Math.min(e.getMessage().length(), 190)));
            orderRepository.save(savedOrder);
            log.error("Order {} execution failed: {}",savedOrder.getId(), e.getMessage());
            // publish order event to Kafka
            publishOrderEvent(ORDER_FAILED_TOPIC, savedOrder, e.getMessage());
        }

        return savedOrder;
    }

    @Override
    public Order getOrder(String orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
    }

    @Override
    public List<Order> getMyOrders(String userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    private void publishOrderEvent(String topic, Order order, String reason) {
        Map<String, Object> orderEvent = new HashMap<>();
        orderEvent.put("orderId", order.getId());
        orderEvent.put("userId", order.getUserId());
        orderEvent.put("symbol", order.getSymbol());
        orderEvent.put("type", order.getType());
        orderEvent.put("quantity", order.getQuantity());
        orderEvent.put("price", order.getPrice());
        orderEvent.put("totalAmount", order.getTotalAmount());
        orderEvent.put("status", order.getStatus().name());
        if(reason != null){
            orderEvent.put("failureReason", reason);
        }

        kafkaTemplate.send(topic,order.getId(), orderEvent);
        log.info("Order event published to Kafka topic {}: {}", topic, order.getId());
    }
}

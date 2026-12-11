package com.trading.orderservice.service;

import com.trading.orderservice.dtos.OrderRequest;
import com.trading.orderservice.entity.Order;
import jakarta.validation.Valid;

import java.util.List;

public interface OrderService {
    Order placeOrder(OrderRequest request);
    Order getOrder(String orderId);
    List<Order> getMyOrders(String userId);
}

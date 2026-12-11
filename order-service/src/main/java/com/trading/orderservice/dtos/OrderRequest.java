package com.trading.orderservice.dtos;

import com.trading.orderservice.entity.enums.OrderType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderRequest {

    private String userId;

    @NotBlank(message = "Symbol cannot be blank")
    private String symbol;

    @NotNull(message = "Order type is required - BUY or SELL")
    private OrderType type;

    @Min(value = 1, message = "Quantity must be at least 1")
    @NotNull(message = "Quantity is required")
    private int quantity;

}

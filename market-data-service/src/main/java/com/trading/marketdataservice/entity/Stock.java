package com.trading.marketdataservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "stocks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Stock {

    @Id
    @Column(name = "symbol", nullable = false, unique = true)
    private String symbol;

    @Column(name = "company_name", nullable = false)
    private String companyName;

    @Column(name = "exchange", nullable = false)
    private String exchange;

    @Column(name = "currency", nullable = false)
    private String currency;

    @Column(name = "initial_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal initialPrice;

    @Column(name = "is_active")
    private boolean active = true;

}

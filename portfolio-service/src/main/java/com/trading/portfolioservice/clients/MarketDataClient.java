package com.trading.portfolioservice.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@FeignClient(name = "market-data-service", url = "${market-data-service.url}")
public interface MarketDataClient {

    @GetMapping("/api/v1/market-data/stocks/{symbol}")
    Map<String, Object> getStockPrice(@PathVariable String symbol);
}


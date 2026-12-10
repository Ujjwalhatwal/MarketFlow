package com.trading.marketdataservice.service;

import com.trading.marketdataservice.dtos.StockPrice;
import com.trading.marketdataservice.entity.Stock;

import java.util.List;

public interface MarketDataService {
    List<StockPrice> getAllPrices();

    StockPrice getPrice(String symbol);

    List<Stock> getAllStocks();
}

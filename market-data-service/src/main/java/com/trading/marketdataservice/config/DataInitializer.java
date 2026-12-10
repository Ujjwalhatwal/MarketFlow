package com.trading.marketdataservice.config;

import com.trading.marketdataservice.entity.Stock;
import com.trading.marketdataservice.repository.StockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
@Order(1)
public class DataInitializer implements CommandLineRunner {

    private final StockRepository stockRepository;

    @Override
    public void run(String... args) throws Exception {
        if(stockRepository.count() > 0){
            log.info("Stock data already initialized");
            return;
        }

        log.info("Stock data not initialized, initializing now...");

        List<Stock> stock = List.of(
                // US Stocks
                new Stock("AAPL", "Apple Inc.", "NASDAQ","USD",BigDecimal.valueOf(189.50), true),
                new Stock("GOOGL", "Alphabet Inc.", "NASDAQ","USD",BigDecimal.valueOf(134.50), true),
                new Stock("AMZN", "Amazon.com, Inc.", "NASDAQ","USD",BigDecimal.valueOf(98.50), true),
                new Stock("MSFT", "Microsoft Corporation", "NASDAQ","USD",BigDecimal.valueOf(250.50), true),
                new Stock("TSLA", "Tesla, Inc.", "NASDAQ","USD",BigDecimal.valueOf(250.50), true),
                new Stock("FB", "Meta Platforms, Inc.", "NASDAQ","USD",BigDecimal.valueOf(250.50), true),
                new Stock("NFLX", "Netflix, Inc.", "NASDAQ","USD",BigDecimal.valueOf(250.50), true),

                // Indian Stocks
                new Stock("RELIANCE", "Reliance Industries Limited", "NSE","INR",BigDecimal.valueOf(250.50), true),
                new Stock("TCS", "Tata Consultancy Services Limited", "NSE","INR",BigDecimal.valueOf(250.50), true),
                new Stock("INFY", "Infosys Limited", "NSE","INR",BigDecimal.valueOf(250.50), true),
                new Stock("HDFCBANK", "HDFC Bank Limited", "NSE","INR",BigDecimal.valueOf(250.50), true),
                new Stock("ICICIBANK", "ICICI Bank Limited", "NSE","INR",BigDecimal.valueOf(250.50), true)
        );

        stockRepository.saveAll(stock);
        log.info("Stock data initialized successfully with {} records", stock.size());
    }
}

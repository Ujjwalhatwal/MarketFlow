package com.trading.marketdataservice.service;

import com.trading.marketdataservice.dtos.StockPrice;
import com.trading.marketdataservice.entity.Stock;
import com.trading.marketdataservice.repository.StockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
@RequiredArgsConstructor
@Order(2)
public class MarketDataServiceImpl implements MarketDataService, CommandLineRunner {

    private final StockRepository stockRepository;
    private final RedisTemplate<String, Object> redisTemplate;
    private final SimpMessagingTemplate messagingTemplate;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final Random random = new Random();
    private final ObjectMapper objectMapper;

    private static final String PRICE_UPDATE_TOPIC = "stock.price.updates";
    private static final String PRICE_KEY_PREFIX = "stock:price:";

    /**
     *  concurrentHashMap - for thread safety
     *  and  to avoid ConcurrentModificationException when multiple threads are trying to access and modify the map at the same time.
     */
    private final Map<String, StockPrice> stockPrices =
            new ConcurrentHashMap<>();

    /**
    *   Initialize stock prices
    * @PostContruct : runs when context is ready.
    * */
    public void run(String ... args) throws Exception {
        log.info("Loading stock data...");

        List<Stock> stocks = stockRepository.findByActiveTrue();

        if(stocks.isEmpty()){
            log.warn("No active stocks found in the database.");
            return;
        }

        stocks.forEach(stock -> {
            StockPrice stockPrice = new StockPrice();
            stockPrice.setSymbol(stock.getSymbol());
            stockPrice.setCompanyName(stock.getCompanyName());
            stockPrice.setPrice(stock.getInitialPrice());
            stockPrice.setChange(BigDecimal.ZERO);
            stockPrice.setChangePercent(BigDecimal.ZERO);
            stockPrice.setHigh(stock.getInitialPrice());
            stockPrice.setLow(stock.getInitialPrice());
            stockPrice.setOpen(stock.getInitialPrice());
            stockPrice.setVolume(0L);
            stockPrice.setTimestamp(LocalDateTime.now());

            stockPrices.put(stock.getSymbol(), stockPrice);
            log.info("Loaded stock for symbol: {} at price : {}", stock.getSymbol(), stock.getInitialPrice());
        });

        log.info("Initialize {} stocks", stockPrices.size());

    }

    /**
     * Scheduled price update - every 2 seconds
     */
    @Scheduled(fixedRateString = "${market.price-update-interval}")
    public void updatePrices(){

        if(stockPrices.isEmpty()){
            log.warn("No stock prices available to update.");
            return;
        }

        stockPrices.forEach(( symbol, currentPrice) -> {
            BigDecimal oldPrice = currentPrice.getPrice();

            // + - 0.5 price movement
            double priceMovement = (random.nextDouble() - 0.5) * 0.5;

            BigDecimal priceChange = oldPrice
                    .multiply(BigDecimal.valueOf(priceMovement /100))
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal newPrice = oldPrice
                    .add(priceChange)
                    .setScale(2, RoundingMode.HALF_UP);

            // prevent negative prices
            if(newPrice.compareTo(BigDecimal.valueOf(1)) < 0){
                newPrice = BigDecimal.valueOf(1);
            }

            BigDecimal changeAmount = newPrice
                    .subtract(currentPrice.getOpen())
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal changePercent = changeAmount
                    .divide(currentPrice.getOpen(), 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);

            // update high and low prices

            BigDecimal newHigh = newPrice
                    .compareTo(currentPrice.getHigh()) > 0
                    ? newPrice : currentPrice.getHigh();

            BigDecimal newLow = newPrice
                    .compareTo(currentPrice.getLow()) < 0
                    ? newPrice : currentPrice.getLow();

            // update the stock price object
            currentPrice.setPrice(newPrice);
            currentPrice.setChange(changeAmount);
            currentPrice.setChangePercent(changePercent);
            currentPrice.setHigh(newHigh);
            currentPrice.setLow(newLow);
            currentPrice.setTimestamp(LocalDateTime.now());

            // 1. Cache in Redis
            redisTemplate.opsForValue().set(
                    PRICE_KEY_PREFIX + symbol, currentPrice);

            // 2. Broadcast via WebSocket -> all clients
            messagingTemplate.convertAndSend(
                    "topic/prices" + symbol,currentPrice);

            // 3. Publish to Kafka topic for other services to consume
            Map<String, Object> priceUpdatedEvent = new HashMap<>();
            priceUpdatedEvent.put("symbol", symbol);
            priceUpdatedEvent.put("price", newPrice);
            priceUpdatedEvent.put("timestamp", LocalDateTime.now().toString());

            kafkaTemplate.send(PRICE_UPDATE_TOPIC,symbol, priceUpdatedEvent);
        });

        log.debug("Prices updated for {} stocks", stockPrices.size());

    }

    // get current price of specific stock from Redis cache,
    @Override
    public StockPrice getPrice(String symbol) {

        String normalizedSymbol = symbol.toUpperCase(
                java.util.Locale.ROOT);

        Object cached = redisTemplate.opsForValue()
                .get(PRICE_KEY_PREFIX + normalizedSymbol);

        if (cached != null) {
            if (cached instanceof StockPrice) {
                return (StockPrice) cached;
            }

            return objectMapper.convertValue(
                    cached, StockPrice.class);
        }

        StockPrice price = stockPrices.get(normalizedSymbol);

        if (price == null) {
            throw new RuntimeException(
                    "Stock not found for symbol: " + normalizedSymbol);
        }

        return price;
    }

    // get all active stocks prices.
    @Override
    public List<StockPrice> getAllPrices() {
        return stockPrices.values().stream().toList();
    }

    // get all stocks
    @Override
    public List<Stock> getAllStocks() {
        return stockRepository.findByActiveTrue();
    }

}

package com.trading.portfolioservice.service;

import com.trading.portfolioservice.entity.Holding;
import com.trading.portfolioservice.repository.HoldingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class PortfolioEventConsumer {

    private final HoldingRepository holdingRepository;

    @KafkaListener(topics = "order.executed")
    public void consumeOrderExecutedEvent(
            @Payload Map<String, Object> payload){
        try{
            String userId = (String) payload.get("userId");
            String symbol = (String) payload.get("symbol");
            String type = (String) payload.get("type");

            int quantity = Integer.parseInt(
                    payload.get("quantity").toString());

            BigDecimal price = new BigDecimal(
                    payload.get("price").toString());
            log.info("Updating portfolio - user: {}, {} x {} at {}",
                    userId, symbol, quantity, price);

            if("BUY".equals(type)){
                addHolding(userId, symbol, quantity, price);
            }else if("SELL".equals(type)) {
                removeHolding(userId, symbol, quantity, price);
            }

        }catch (Exception e){
            log.error("Error updating portfolio : {}", e.getMessage());
        }
    }

    /**
     * Add a new holding or update existing holding after a BUY order is executed.
     * Calculate new average buy price and total invested.
     * @param userId
     * @param symbol
     * @param quantity
     * @param price
     */
    private void addHolding(String userId, String symbol,
                            int quantity, BigDecimal price) {
        Holding holding = holdingRepository.findByUserIdAndSymbol(userId, symbol)
                .orElse(null);

        if(holding == null){
            // First time buying this stock, create a new holding
            holding = new Holding();
            holding.setUserId(userId);
            holding.setSymbol(symbol);
            holding.setCompanyName(symbol);
            holding.setQuantity(quantity);
            holding.setAverageBuyPrice(price);
            holding.setTotalInvested(price.multiply(BigDecimal.valueOf(quantity)));
        }
        else{
            // Already holding this stock, update the existing holding
            int newQuantity = holding.getQuantity() + quantity;
            BigDecimal newTotalInvested = holding.getTotalInvested()
                    .add(price.multiply(BigDecimal.valueOf(quantity)));

            BigDecimal newAvgPrice = newTotalInvested
                    .divide(BigDecimal.valueOf(newQuantity), 2,
                            RoundingMode.HALF_UP);

            holding.setQuantity(newQuantity);
            holding.setAverageBuyPrice(newAvgPrice);
            holding.setTotalInvested(newTotalInvested);
        }

        holdingRepository.save(holding);
        log.info("Holding updated: {} {} shares of {}", userId, holding.getQuantity(), symbol);
    }

    /**
     * Remove or update existing holding after a SELL order is executed.
     * Calculate new average buy price and total invested.
     * @param userId
     * @param symbol
     * @param quantity
     * @param price
     */
    private void removeHolding(String userId, String symbol,
                               int quantity, BigDecimal price) {
        Holding holding = holdingRepository.findByUserIdAndSymbol(userId, symbol)
                .orElseThrow(() ->
                                new RuntimeException("Holding not found for user: " + userId + ", symbol: " + symbol));

        if(holding.getQuantity() < quantity){
            throw new RuntimeException("Insufficient shares to sell for user: " + userId + ", symbol: " + symbol);
        }

        int newQuantity = holding.getQuantity() - quantity;
        if(newQuantity == 0){
            // Sold all shares, remove the holding
            holdingRepository.delete(holding);
            log.info("Holding removed: {} sold all shares of {}", userId, symbol);
        }
        else{
            // Update the holding with new quantity and total invested
            BigDecimal newInvested = holding.getAverageBuyPrice()
                            .multiply(BigDecimal.valueOf(newQuantity));

            holding.setQuantity(newQuantity);
            holding.setTotalInvested(newInvested);
            holdingRepository.save(holding);
            log.info("Holding reduced: {} {} shares of {}", userId, newQuantity, symbol);
        }
    }
}

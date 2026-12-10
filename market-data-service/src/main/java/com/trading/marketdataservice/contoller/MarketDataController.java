package com.trading.marketdataservice.contoller;

import com.trading.marketdataservice.dtos.StockPrice;
import com.trading.marketdataservice.entity.Stock;
import com.trading.marketdataservice.service.MarketDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/market-data")
@RequiredArgsConstructor
public class MarketDataController {

    private final MarketDataService marketDataService;

    // get all stocks with current prices, this will be used to show the current prices of all stocks in the market
    @GetMapping("/stocks")
    public ResponseEntity<List<StockPrice>> getAllStocksPrices(){
        return ResponseEntity.ok(
                marketDataService.getAllPrices()
        );
    }

    // get current price of specific stock
    @GetMapping("/stocks/{symbol}")
    public ResponseEntity<StockPrice> getStockPrice(
            @PathVariable String symbol){
        return ResponseEntity.ok(
                marketDataService.getPrice(symbol.toUpperCase())
        );
    }

    // get list of all stocks, shows which stocks are available in the market for trading
    @GetMapping("/stocks/list")
    public ResponseEntity<List<Stock>> getStockList(){
        return ResponseEntity.ok(
                marketDataService.getAllStocks()
        );

    }

}

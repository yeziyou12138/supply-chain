package com.example.supplychain.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.supplychain.common.Result;
import com.example.supplychain.entity.Stock;
import com.example.supplychain.entity.StockLog;
import com.example.supplychain.mapper.StockLogMapper;
import com.example.supplychain.mapper.StockMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;


import java.time.LocalDateTime;

@RestController
@RequestMapping("/stock")
public class StockController {
    @Autowired
    private StockMapper stockMapper;
    @Autowired
    private StockLogMapper stockLogMapper;

    @GetMapping("/{productId}")
    public Result<Stock> getStock(@PathVariable Long productId) {
        Stock stock = stockMapper.selectOne(new LambdaQueryWrapper<Stock>().eq(Stock::getProductId, productId));
        return Result.success(stock);
    }
    @PostMapping("/in")
    @Transactional(rollbackFor = Exception.class)
    public Result<Stock> stockIn(@RequestBody Stock stock) {
        Stock dbStock = stockMapper.selectOne(new LambdaQueryWrapper<Stock>().eq(Stock::getProductId, stock.getProductId()));
        dbStock.setQuantity(dbStock.getQuantity() + stock.getQuantity());
        stockMapper.updateById(dbStock);
        stockLogMapper.insert(new StockLog(null, stock.getProductId(), stock.getQuantity(), 1, null, LocalDateTime.now(), null));
        return Result.success(dbStock);
    }
}

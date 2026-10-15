package com.example.supplychain.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.supplychain.entity.Stock;
import com.example.supplychain.mapper.StockMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class StockWarningTask {
    @Autowired
    private StockMapper stockMapper;

    @Scheduled(cron = "*/10 * * * * ?")
    public void scanStock() {
        List<Stock> warningStocks = stockMapper.selectList(new LambdaQueryWrapper<Stock>().apply("quantity < warn_threshold"));
        for (Stock stock : warningStocks) {
            System.out.println("库存预警 商品ID=" + stock.getProductId()
                    + " 当前库存=" + stock.getQuantity()
                    + " 阈值=" + stock.getWarnThreshold());
        }
        System.out.println("本次扫描：预警 " + warningStocks.size() + " 个商品");
    }
}

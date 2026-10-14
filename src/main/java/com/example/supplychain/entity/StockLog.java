package com.example.supplychain.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class StockLog {
    private Long id;
    private Long productId;
    private Integer changeQuantity;
    private Integer type;
    private String orderNo;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;

    public StockLog() {
    }

    public StockLog(Long id, Long productId, Integer changeQuantity, Integer type, String orderNo, LocalDateTime createTime, Integer deleted) {
        this.id = id;
        this.productId = productId;
        this.changeQuantity = changeQuantity;
        this.type = type;
        this.orderNo = orderNo;
        this.createTime = createTime;
        this.deleted = deleted;
    }
}

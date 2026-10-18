package com.example.supplychain.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("logistics")
public class Logistics {
    private Long id;
    private String orderNo;
    private String trackingNo;
    private Integer status; // 1发货 2运输 3签收 4异常
    private LocalDateTime eta;
    private Integer exception; // 0正常 1异常
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;

    public Logistics() {
    }

    public Logistics(Long id, String orderNo, String trackingNo, Integer status, LocalDateTime eta, Integer exception, LocalDateTime createTime, LocalDateTime updateTime, Integer deleted) {
        this.id = id;
        this.orderNo = orderNo;
        this.trackingNo = trackingNo;
        this.status = status;
        this.eta = eta;
        this.exception = exception;
        this.createTime = createTime;
        this.updateTime = updateTime;
        this.deleted = deleted;
    }
}

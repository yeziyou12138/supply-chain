package com.example.supplychain.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;


import java.time.LocalDateTime;

@Data
public class Stock {
    private Long id;
    private Long productId;
    private Integer quantity;
    private Integer warnThreshold;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;

}

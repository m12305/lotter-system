package com.example.lotterysystem.entity;


import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

@Data
@TableName("prize")
public class PrizeInfo {

    Long id;

    String name;

    String description;

    BigDecimal price;

    String imageUrl;


    private Date gmtCreate;
    private Date gmtModified;
}

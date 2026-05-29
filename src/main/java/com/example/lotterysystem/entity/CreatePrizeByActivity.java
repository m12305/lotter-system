package com.example.lotterysystem.entity;


import com.baomidou.mybatisplus.annotation.TableName;
import com.example.lotterysystem.Mapper.PrizeMapper;
import lombok.Data;

import java.util.Date;

@Data
@TableName("activity_prize")
public class CreatePrizeByActivity {

    private Long id;

    private Long activityId;

    /**
     * 活动关联的奖品id
     */
    private Long prizeId;
    /**
     * 奖品数量
     */
    private Long prizeAmount;
    /**
     * 奖品等奖
     */
    private String prizeTiers;

    private String status;


    private Date gmtCreate;


    private Date gmtModified;

}

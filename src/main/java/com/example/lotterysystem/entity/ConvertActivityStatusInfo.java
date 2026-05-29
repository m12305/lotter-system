package com.example.lotterysystem.entity;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
public class ConvertActivityStatusInfo {

    /**
     * 活动id
     */
    private Long activityId;

    /**
     * 活动目标状态
     */
    private String targetActivityStatus;

    /**
     * 奖品id
     */
    private Long prizeId;

    /**
     * 奖品目标状态
     */
    private String targetPrizeStatus;

    /**
     * 人员id列表
     */
    private List<Long> userIds;

    /**
     * 人员目标状态
     */
    private String targetUserStatus;
}

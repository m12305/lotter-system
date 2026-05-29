package com.example.lotterysystem.dto.request;


import lombok.Data;

@Data
public class ShowWinningRecordsRequest {

    /**
     * 活动id
     */
    private Long activityId;

    /**
     * 奖品id
     */
    private Long prizeId;
}

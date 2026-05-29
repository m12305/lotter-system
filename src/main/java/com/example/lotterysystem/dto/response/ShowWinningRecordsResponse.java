package com.example.lotterysystem.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.Date;


@Data
public class ShowWinningRecordsResponse {

    /**
     * 中奖者id
     */
    private Long winnerId;

    /**
     * 中奖者姓名
     */
    private String winnerName;

    /**
     * 奖品名
     */
    private String prizeName;

    /**
     * 等级
     */
    private String prizeTier;

    /**
     * 中奖时间
     */
    private Date winningTime;
}

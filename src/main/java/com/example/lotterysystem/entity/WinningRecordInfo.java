package com.example.lotterysystem.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("winning_record")
public class WinningRecordInfo {
    private Long Id;

    private Long activityId;

    private String activityName;

    private Long prizeId;

    private String prizeName;

    private String prizeTier;

    private Long winnerId;

    private String winnerName;

    private String winnerEmail;

    private String winnerPhoneNumber;

    private Date winningTime;

    private Date gmtCreate;
    private Date gmtModified;

}

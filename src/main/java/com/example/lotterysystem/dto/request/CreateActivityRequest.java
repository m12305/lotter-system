package com.example.lotterysystem.dto.request;


import com.example.lotterysystem.entity.CreatePrizeByActivity;
import com.example.lotterysystem.entity.CreateUserByActivity;
import lombok.Data;

import java.util.List;
@Data
public class CreateActivityRequest {

    /**
     * 活动名称
     */
    private String activityName;
    /**
     * 描述
     */
    private String description;
    /**
     * 活动关联奖品列表
     */
    private List<CreatePrizeByActivity> activityPrizeList;
    /**
     * 活动关联人员列表
     */
    private List<CreateUserByActivity> activityUserList;

}

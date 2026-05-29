package com.example.lotterysystem.Service;


import com.example.lotterysystem.dto.request.CreateActivityRequest;
import com.example.lotterysystem.dto.response.CreateActivityResponse;
import com.example.lotterysystem.dto.response.FindActivityListResponse;
import com.example.lotterysystem.entity.ActivityDetailInfo;
import com.example.lotterysystem.entity.ActivityInfo;

import java.util.List;

public interface ActivityService {

    //创建活动
    CreateActivityResponse createActivity(CreateActivityRequest request);


    //分页查询活动列表
    FindActivityListResponse findActivityList(int currentPage, int pageSize);


    //获取活动详情
    ActivityDetailInfo getActivityDetail(Long activityId);

    void cacheActivity(Long activityId);

}

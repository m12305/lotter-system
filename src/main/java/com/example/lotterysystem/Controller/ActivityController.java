package com.example.lotterysystem.Controller;


import com.example.lotterysystem.Common.Exception.ControllerException;
import com.example.lotterysystem.Common.Utils.Result;
import com.example.lotterysystem.Service.impl.ActivityServiceImpl;
import com.example.lotterysystem.dto.request.CreateActivityRequest;
import com.example.lotterysystem.dto.request.FindActivityListRequest;
import com.example.lotterysystem.dto.response.CreateActivityResponse;
import com.example.lotterysystem.dto.response.FindActivityListResponse;
import com.example.lotterysystem.entity.ActivityDetailInfo;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@Slf4j
@RequestMapping("/activity")
public class ActivityController {

    @Autowired
    private ActivityServiceImpl activityService;


    @RequestMapping("/create")
    Result<CreateActivityResponse> createActivity(@RequestBody CreateActivityRequest request){
        log.info("创建活动");
        return Result.success("",activityService.createActivity(request));
    }

    @RequestMapping("/find-list")
    Result<FindActivityListResponse> findActivityList(@RequestBody FindActivityListRequest request){
        //校验request
        if (request == null){
            throw new ControllerException(500,"查询请求为空");
        }
        int currentPage = request.getCurrentPage();
        int pageSize = request.getPageSize();
        //调用Service
        FindActivityListResponse activityList = activityService.findActivityList(currentPage, pageSize);
        return Result.success("",activityList);
    }

    @RequestMapping("/get-detail")
    Result<ActivityDetailInfo> getActivityDetail(Long activityId){
        return Result.success("",activityService.getActivityDetail(activityId));
    }


}

package com.example.lotterysystem.Service.activityStatusHandler.operator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.lotterysystem.Mapper.ActivityUserMapper;
import com.example.lotterysystem.entity.ConvertActivityStatusInfo;
import com.example.lotterysystem.entity.CreateUserByActivity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.CollectionUtils;

import java.util.List;

public class ActivityUserOperator extends AbstractActivityOperator{

    @Autowired
    private ActivityUserMapper activityUserMapper;

    @Override
    public Integer sequence() {
        return 1;
    }

    @Override
    public Boolean needConvert(ConvertActivityStatusInfo convertActivityStatusDTO) {

        //参数校验，活动Id,人员列表，目标状态
        Long activityId = convertActivityStatusDTO.getActivityId();
        List<Long> userIds = convertActivityStatusDTO.getUserIds();
        String targetUserStatus = convertActivityStatusDTO.getTargetUserStatus();
        if (null == activityId
                || CollectionUtils.isEmpty(userIds)
                || null == targetUserStatus) {
            return false;
        }

        //获取活动人员列表
        List<CreateUserByActivity> activityUserDOList = activityUserMapper.selectBatchIds(userIds);

        if (CollectionUtils.isEmpty(activityUserDOList)) {
            return false;
        }

        //活动人员列表里有一个的状态和 目标状态 相同 都不做修改
        for (CreateUserByActivity auDO : activityUserDOList) {
            if (auDO.getStatus().equalsIgnoreCase(targetUserStatus)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public Boolean convert(ConvertActivityStatusInfo convertActivityStatusDTO) {
        Long activityId = convertActivityStatusDTO.getActivityId();
        List<Long> userIds = convertActivityStatusDTO.getUserIds();
        String targetStatus = convertActivityStatusDTO.getTargetUserStatus();

        try {
            //根据 活动Id和人员列表Id  批量修改 活动人员 的状态
            LambdaQueryWrapper<CreateUserByActivity> uWrapper = new LambdaQueryWrapper<>();
            uWrapper.eq(CreateUserByActivity::getActivityId,activityId);
            uWrapper.in(CreateUserByActivity::getUserId,userIds);

            CreateUserByActivity updateUser = new CreateUserByActivity();
            updateUser.setStatus(targetStatus);

            activityUserMapper.update(updateUser,uWrapper);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}

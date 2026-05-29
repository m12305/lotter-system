package com.example.lotterysystem.Service.activityStatusHandler.operator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.lotterysystem.Common.enums.ActivityPrizeStatusEnum;
import com.example.lotterysystem.Mapper.ActivityMapper;
import com.example.lotterysystem.Mapper.ActivityPrizeMapper;
import com.example.lotterysystem.entity.ActivityInfo;
import com.example.lotterysystem.entity.ConvertActivityStatusInfo;
import com.example.lotterysystem.entity.CreatePrizeByActivity;
import org.springframework.beans.factory.annotation.Autowired;

public class ActivityOperator extends AbstractActivityOperator{

    @Autowired
    private ActivityMapper activityMapper;
    @Autowired
    private ActivityPrizeMapper activityPrizeMapper;

    @Override
    public Integer sequence() {
        return 2;
    }

    @Override
    public Boolean needConvert(ConvertActivityStatusInfo convertActivityStatusDTO) {
        Long activityId = convertActivityStatusDTO.getActivityId();
        String targetStatus = convertActivityStatusDTO.getTargetActivityStatus();

        if (null == activityId
                || null == targetStatus) {
            return false;
        }
        ActivityInfo activityDO = activityMapper.selectById(activityId);
        if (null == activityDO) {
            return false;
        }
        // 当前活动状态与传入的状态一致，不处理
        if (targetStatus.equalsIgnoreCase(activityDO.getStatus())) {
            return false;
        }

        // 需要判断奖品是否全部抽完
        // 查询 INIT 状态的奖品个数
        LambdaQueryWrapper<CreatePrizeByActivity> pWrapper = new LambdaQueryWrapper<>();
        pWrapper.eq(CreatePrizeByActivity::getActivityId,activityId);
        pWrapper.eq(CreatePrizeByActivity::getStatus,ActivityPrizeStatusEnum.INIT.name());
        int count = activityPrizeMapper.selectList(pWrapper).size();
        if (count > 0) {
            return false;
        }
        return true;
    }

    @Override
    public Boolean convert(ConvertActivityStatusInfo convertActivityStatusDTO) {
        try {
            LambdaQueryWrapper<ActivityInfo> pWrapper = new LambdaQueryWrapper<>();
            pWrapper.eq(ActivityInfo::getId,convertActivityStatusDTO.getActivityId());
            // 构建要更新的对象（只给需要更新的字段赋值）
            ActivityInfo updateActivityPrize = new ActivityInfo();
            updateActivityPrize.setStatus(convertActivityStatusDTO.getTargetActivityStatus());
            activityMapper.update(updateActivityPrize,pWrapper);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}

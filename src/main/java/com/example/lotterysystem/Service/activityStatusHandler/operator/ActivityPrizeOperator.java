package com.example.lotterysystem.Service.activityStatusHandler.operator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.lotterysystem.Mapper.ActivityPrizeMapper;
import com.example.lotterysystem.entity.ConvertActivityStatusInfo;
import com.example.lotterysystem.entity.CreatePrizeByActivity;
import org.springframework.beans.factory.annotation.Autowired;

public class ActivityPrizeOperator extends AbstractActivityOperator{

    @Autowired
    private ActivityPrizeMapper activityPrizeMapper;
    @Override
    public Integer sequence() {
        return 1;
    }

    @Override
    public Boolean needConvert(ConvertActivityStatusInfo convertActivityStatusDTO) {
        Long activityId = convertActivityStatusDTO.getActivityId();
        Long prizeId = convertActivityStatusDTO.getPrizeId();
        String targetPrizeStatus = convertActivityStatusDTO.getTargetPrizeStatus();
        if (null == activityId
                || null == prizeId
                || null == targetPrizeStatus) {
            return false;
        }

        LambdaQueryWrapper<CreatePrizeByActivity> pWrapper = new LambdaQueryWrapper<>();
        pWrapper.eq(CreatePrizeByActivity::getActivityId,activityId);
        pWrapper.eq(CreatePrizeByActivity::getPrizeId,prizeId);

        CreatePrizeByActivity activityPrizeDO = activityPrizeMapper.selectOne(pWrapper);

        if (null == activityPrizeDO) {
            return false;
        }

        // 判断当前奖品状态和目标状态是否一致
        if (targetPrizeStatus.equalsIgnoreCase(activityPrizeDO.getStatus())) {
            return false;
        }
        return true;
    }

    @Override
    public Boolean convert(ConvertActivityStatusInfo convertActivityStatusDTO) {
        Long activityId = convertActivityStatusDTO.getActivityId();
        Long prizeId = convertActivityStatusDTO.getPrizeId();
        String targetPrizeStatus = convertActivityStatusDTO.getTargetPrizeStatus();
        try {
            LambdaQueryWrapper<CreatePrizeByActivity> pWrapper = new LambdaQueryWrapper<>();
            pWrapper.eq(CreatePrizeByActivity::getActivityId,activityId);
            pWrapper.eq(CreatePrizeByActivity::getPrizeId,prizeId);
            CreatePrizeByActivity update = new CreatePrizeByActivity();
            update.setStatus(targetPrizeStatus);
            activityPrizeMapper.update(update,pWrapper);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}

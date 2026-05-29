package com.example.lotterysystem.Service.activityStatusHandler;

import com.example.lotterysystem.entity.ConvertActivityStatusInfo;

public interface ActivityStatusManager {

    /**
     * 处理活动相关状态转换
     *
     * @param convertActivityStatusDTO
     */
    void handlerEvent(ConvertActivityStatusInfo convertActivityStatusDTO);


    /**
     * 回滚处理活动相关状态
     *
     * @param convertActivityStatusDTO
     */
    void rollbackHandlerEvent(ConvertActivityStatusInfo convertActivityStatusDTO);

}

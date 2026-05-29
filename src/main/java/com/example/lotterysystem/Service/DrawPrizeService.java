package com.example.lotterysystem.Service;


import com.example.lotterysystem.dto.request.DrawPrizeRequest;
import com.example.lotterysystem.dto.request.ShowWinningRecordsRequest;
import com.example.lotterysystem.dto.response.ShowWinningRecordsResponse;
import com.example.lotterysystem.entity.WinningRecordInfo;

import java.util.List;

public interface DrawPrizeService {

    //抽奖
    void drawPrize(DrawPrizeRequest request);

    Boolean checkDrawPrizeParam(DrawPrizeRequest request);


    //保存中奖记录
    List<WinningRecordInfo> saveWinnerRecords(DrawPrizeRequest request);

    void deleteRecords(Long activityId, Long prizeId);

    /**
     * 获取中奖记录
     *
     * @return
     */
    List<ShowWinningRecordsResponse> getRecords(ShowWinningRecordsRequest request);

}

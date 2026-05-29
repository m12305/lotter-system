package com.example.lotterysystem.Controller;


import com.example.lotterysystem.Common.Utils.Result;
import com.example.lotterysystem.Service.impl.DrawPrizeServiceImpl;
import com.example.lotterysystem.dto.request.DrawPrizeRequest;
import com.example.lotterysystem.dto.request.ShowWinningRecordsRequest;
import com.example.lotterysystem.dto.response.ShowWinningRecordsResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@Slf4j
public class DrawPrizeController {

    @Autowired
    private DrawPrizeServiceImpl drawPrizeService;

    @RequestMapping("/draw-prize")
    public Result<Boolean> drawPrize(@Validated @RequestBody DrawPrizeRequest request){
        log.info("drawPrize:{}",request);
        //调用Service
        drawPrizeService.drawPrize(request);
        return Result.success("",true);
    }


    @RequestMapping("/show-winningRecords")
    public Result<List<ShowWinningRecordsResponse>>  showWinningRecords(ShowWinningRecordsRequest request){
        return Result.success("",drawPrizeService.getRecords(request));
    }

}

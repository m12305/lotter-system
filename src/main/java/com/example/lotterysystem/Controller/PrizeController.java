package com.example.lotterysystem.Controller;


import com.example.lotterysystem.Common.Utils.Result;
import com.example.lotterysystem.Service.impl.PrizeServiceImpl;
import com.example.lotterysystem.dto.request.CreatePrizeRequest;
import com.example.lotterysystem.dto.request.PrizelistRequest;
import com.example.lotterysystem.dto.response.CreatePrizeResponse;
import com.example.lotterysystem.dto.response.PrizelistResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

@Controller
@RequestMapping("/prize")
public class PrizeController {

    @Autowired
    private PrizeServiceImpl prizeService;

    @RequestMapping("/create")
    public Result<CreatePrizeResponse> createPrize (@RequestPart("param") CreatePrizeRequest createPrizeRequest,
                                                    @RequestPart("prizePic") MultipartFile file){

        return Result.success("创建成功", prizeService.createPrize(createPrizeRequest,file));

    }


    @RequestMapping("/getList")
    public Result<PrizelistResponse> prizeList (PrizelistRequest request){
        return Result.success("",prizeService.prizeList(request));
    }

}

package com.example.lotterysystem.Service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.lotterysystem.Mapper.PrizeMapper;
import com.example.lotterysystem.Service.PrizeService;
import com.example.lotterysystem.dto.request.CreatePrizeRequest;
import com.example.lotterysystem.dto.request.PrizelistRequest;
import com.example.lotterysystem.dto.response.CreatePrizeResponse;
import com.example.lotterysystem.dto.response.PrizelistResponse;
import com.example.lotterysystem.entity.PrizeInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class PrizeServiceImpl implements PrizeService {

    @Autowired
    private PictureServiceImpl pictureService;

    @Autowired
    private PrizeMapper prizeMapper;

    @Override
    public CreatePrizeResponse createPrize(CreatePrizeRequest request, MultipartFile file) {

        //1 存储图片，获得图片url
        String url = pictureService.savePicture(file);

        //2 执行插入操作
        PrizeInfo prizeInfo = new PrizeInfo();
        prizeInfo.setName(request.getPrizeName());
        prizeInfo.setDescription(request.getDescription());
        prizeInfo.setImageUrl(url);

        prizeMapper.insert(prizeInfo);

        //3 返回奖品ID
        return CreatePrizeResponse.builder()
                .prizeId(prizeInfo.getId())
                .build();
    }

    @Override
    public PrizelistResponse prizeList(PrizelistRequest request) {

        // 构建分页条件
        Page<PrizeInfo> page = new Page<>(request.getCurrentPage(), request.getPageSize());
        // 执行查询（id 倒序）
        IPage<PrizeInfo> iPage = prizeMapper.selectPage(page,
                new LambdaQueryWrapper<PrizeInfo>()
                        .orderByDesc(PrizeInfo::getId)
        );
        // 获取结果
        long total = iPage.getTotal();
        List<PrizeInfo> list = iPage.getRecords();
        return PrizelistResponse.builder()
                .total((int)total)
                .records(list)
                .build();
    }


}

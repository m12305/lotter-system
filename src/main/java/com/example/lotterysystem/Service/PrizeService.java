package com.example.lotterysystem.Service;


import com.example.lotterysystem.dto.request.CreatePrizeRequest;
import com.example.lotterysystem.dto.request.PrizelistRequest;
import com.example.lotterysystem.dto.response.CreatePrizeResponse;
import com.example.lotterysystem.dto.response.PrizelistResponse;
import org.springframework.web.multipart.MultipartFile;

public interface PrizeService {

    CreatePrizeResponse createPrize(CreatePrizeRequest createPrizeRequest, MultipartFile file);

    PrizelistResponse prizeList(PrizelistRequest request);

}

package com.example.lotterysystem.dto.response;


import com.example.lotterysystem.entity.PrizeInfo;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PrizelistResponse {

    private Integer total;

    private List<PrizeInfo> records;

}

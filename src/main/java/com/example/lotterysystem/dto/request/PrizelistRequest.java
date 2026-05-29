package com.example.lotterysystem.dto.request;

import lombok.Data;

@Data
public class PrizelistRequest {

    private Integer currentPage = 1;

    private Integer pageSize = 10;

}

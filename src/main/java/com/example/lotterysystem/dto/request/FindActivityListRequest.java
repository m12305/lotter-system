package com.example.lotterysystem.dto.request;

import lombok.Data;

@Data
public class FindActivityListRequest {

    private Integer currentPage = 1;

    private Integer pageSize = 10;

}

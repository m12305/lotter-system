package com.example.lotterysystem.dto.request;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreatePrizeRequest {

    String prizeName;

    String description;

    BigDecimal price;

}

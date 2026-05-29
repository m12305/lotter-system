package com.example.lotterysystem.dto.response;

import com.example.lotterysystem.entity.ActivityInfo;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class FindActivityListResponse {

    private long total;

    private List<ActivityInfo> records;

}

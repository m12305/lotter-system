package com.example.lotterysystem.entity;


import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("activity")
public class ActivityInfo {

    Long id;

    String activityName;

    String description;

    String status;


    private Date gmtCreate;
    private Date gmtModified;

}

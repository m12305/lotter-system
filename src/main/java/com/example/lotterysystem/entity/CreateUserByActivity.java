package com.example.lotterysystem.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("activity_user")
public class CreateUserByActivity {

    private Long id;

    private Long activityId;

    /**
     * 活动关联的人员id
     */
    private Long userId;
    /**
     * 姓名
     */
    private String userName;

    private String status;

    private Date gmtCreate;

    private Date gmtModified;
}

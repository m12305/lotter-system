package com.example.lotterysystem.Common.enums;


import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum ActivityPrizeLevelEnum {

    FIRST_PRIZE(1, "一等奖"),

    SECOND_PRIZE(2, "二等奖"),

    THIRD_PRIZE(3, "三等奖");

    private final Integer code;

    private final String message;

    public static ActivityPrizeLevelEnum forName(String name) {
        for (ActivityPrizeLevelEnum activityPrizeLevelEnum : ActivityPrizeLevelEnum.values()) {
            if (activityPrizeLevelEnum.name().equalsIgnoreCase(name)) {
                return activityPrizeLevelEnum;
            }
        }
        return null;
    }

}

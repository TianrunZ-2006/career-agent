package com.zhaotianrun.careeragent;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class CareerRequest {

    @NotBlank(message = "请输入目标岗位")
    private String targetRole = "Java 开发实习生";

    @NotBlank(message = "请输入你目前掌握的技能")
    private String currentSkills = "Java 基础、C/C++ 基础、MySQL、Navicat、Spring Boot 入门、GitHub";

    @Min(value = 2, message = "每周至少投入 2 小时")
    @Max(value = 40, message = "每周投入时间不能超过 40 小时")
    private int weeklyHours = 10;

    @Min(value = 2, message = "计划周期至少 2 周")
    @Max(value = 16, message = "计划周期不能超过 16 周")
    private int weeks = 8;

    public String getTargetRole() {
        return targetRole;
    }

    public void setTargetRole(String targetRole) {
        this.targetRole = targetRole;
    }

    public String getCurrentSkills() {
        return currentSkills;
    }

    public void setCurrentSkills(String currentSkills) {
        this.currentSkills = currentSkills;
    }

    public int getWeeklyHours() {
        return weeklyHours;
    }

    public void setWeeklyHours(int weeklyHours) {
        this.weeklyHours = weeklyHours;
    }

    public int getWeeks() {
        return weeks;
    }

    public void setWeeks(int weeks) {
        this.weeks = weeks;
    }
}


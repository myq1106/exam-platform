package com.exam.service;

import java.util.Map;

/**
 * 角色化数据看板 Service。
 *
 * @author exam
 */
public interface DashboardService {

    /**
     * 按当前登录角色返回工作台数据：指标卡片、趋势、最近记录、班级概览等。
     */
    Map<String, Object> overview();
}

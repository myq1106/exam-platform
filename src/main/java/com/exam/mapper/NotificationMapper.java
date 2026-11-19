package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.Notification;
import org.apache.ibatis.annotations.Mapper;

/**
 * 消息通知 Mapper。
 *
 * @author exam
 */
@Mapper
public interface NotificationMapper extends BaseMapper<Notification> {
}

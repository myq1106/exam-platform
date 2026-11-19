package com.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.exam.entity.OperationLog;
import com.exam.mapper.OperationLogMapper;
import com.exam.service.OperationLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import cn.hutool.core.util.StrUtil;

/**
 * 操作日志 Service 实现。
 *
 * @author exam
 */
@Slf4j
@Service
public class OperationLogServiceImpl extends ServiceImpl<OperationLogMapper, OperationLog>
        implements OperationLogService {

    @Async("examEventExecutor")
    @Override
    public void record(OperationLog operationLog) {
        try {
            save(operationLog);
        } catch (Exception e) {
            log.warn("记录操作日志失败：{}", e.getMessage());
        }
    }

    @Override
    public Page<OperationLog> pageLogs(long pageNum, long pageSize, String username, String path) {
        return page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<OperationLog>()
                .like(StrUtil.isNotBlank(username), OperationLog::getUsername, username)
                .like(StrUtil.isNotBlank(path), OperationLog::getPath, path)
                .orderByDesc(OperationLog::getCreateTime));
    }
}

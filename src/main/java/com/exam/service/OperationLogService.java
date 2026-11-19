package com.exam.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.entity.OperationLog;

/**
 * 操作日志 Service。
 *
 * @author exam
 */
public interface OperationLogService extends IService<OperationLog> {

    /**
     * 异步落库一条操作日志（失败不影响业务）。
     */
    void record(OperationLog operationLog);

    /**
     * 管理员分页查询操作日志。
     */
    Page<OperationLog> pageLogs(long pageNum, long pageSize, String username, String path);
}

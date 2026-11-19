package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.PointsAccount;
import org.apache.ibatis.annotations.Mapper;

/**
 * 积分账户 Mapper。
 *
 * @author exam
 */
@Mapper
public interface PointsAccountMapper extends BaseMapper<PointsAccount> {
}

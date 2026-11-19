package com.exam.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.exam.dto.req.DiscussionCreateReq;
import com.exam.dto.req.DiscussionReplyReq;
import com.exam.entity.Discussion;
import com.exam.vo.DiscussionVO;

/**
 * 答疑讨论 Service。
 *
 * @author exam
 */
public interface DiscussionService extends IService<Discussion> {

    /**
     * 分页查询答疑主题。
     */
    Page<DiscussionVO> pageDiscussions(String keyword, Integer status, Long courseId,
                                       long pageNum, long pageSize);

    /**
     * 主题详情（含回复列表）。
     */
    DiscussionVO getDiscussionDetail(Long id);

    /**
     * 发起答疑主题。
     */
    DiscussionVO createDiscussion(DiscussionCreateReq req);

    /**
     * 回复主题。
     */
    void replyDiscussion(Long id, DiscussionReplyReq req);

    /**
     * 标记主题为已解决。
     */
    void resolveDiscussion(Long id);

    /**
     * 删除主题（发起人或教师/管理员）。
     */
    void deleteDiscussion(Long id);
}

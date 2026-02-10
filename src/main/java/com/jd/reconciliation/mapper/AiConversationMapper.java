package com.jd.reconciliation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jd.reconciliation.entity.AiConversation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * AI对话历史Mapper
 *
 * @author reconciliation-platform
 */
@Mapper
public interface AiConversationMapper extends BaseMapper<AiConversation> {

    /**
     * 根据会话ID查询对话历史（按创建时间升序）
     *
     * @param conversationId 会话ID
     * @return 对话历史列表
     */
    List<AiConversation> selectByConversationIdOrderByTime(@Param("conversationId") String conversationId);
}

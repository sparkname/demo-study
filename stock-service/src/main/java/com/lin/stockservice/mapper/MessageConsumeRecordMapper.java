package com.lin.stockservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lin.stockservice.entity.MessageConsumeRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 消息消费记录 Mapper
 */
@Mapper
public interface MessageConsumeRecordMapper extends BaseMapper<MessageConsumeRecord> {
    
    /**
     * 检查消息是否已被消费
     */
    @Select("SELECT COUNT(*) FROM message_consume_record WHERE message_id = #{messageId} AND topic = #{topic} AND consumer_group = #{consumerGroup}")
    int checkMessageConsumed(@Param("messageId") String messageId, 
                             @Param("topic") String topic, 
                             @Param("consumerGroup") String consumerGroup);
}

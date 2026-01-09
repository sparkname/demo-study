package com.lin.stockservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lin.stockservice.entity.AiFaq;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * AI FAQ 知识库 Mapper
 */
@Mapper
public interface AiFaqMapper extends BaseMapper<AiFaq> {

    /**
     * 搜索匹配的 FAQ
     */
    @Select("SELECT * FROM ai_faq WHERE question LIKE CONCAT('%', #{keyword}, '%') " +
            "OR keywords LIKE CONCAT('%', #{keyword}, '%') " +
            "ORDER BY hit_count DESC LIMIT #{limit}")
    List<AiFaq> searchByKeyword(@Param("keyword") String keyword, @Param("limit") int limit);

    /**
     * 增加命中次数
     */
    @Update("UPDATE ai_faq SET hit_count = hit_count + 1 WHERE id = #{id}")
    int incrementHitCount(@Param("id") Long id);

    /**
     * 按分类获取 FAQ
     */
    @Select("SELECT * FROM ai_faq WHERE category = #{category} ORDER BY hit_count DESC")
    List<AiFaq> getByCategory(@Param("category") String category);
}

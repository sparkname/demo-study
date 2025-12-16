package com.lin.stockservice.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;

@TableName("stock_tbl") // 对应数据库表名
public class Stock {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private String commodityCode;
    private Integer count;

    // Getter 和 Setter 方法 (你可以手写，也可以用 IDEA 快捷键 Alt+Insert 生成)
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getCommodityCode() { return commodityCode; }
    public void setCommodityCode(String commodityCode) { this.commodityCode = commodityCode; }
    public Integer getCount() { return count; }
    public void setCount(Integer count) { this.count = count; }
}
package com.lin.stockservice.controller;

import com.baomidou.mybatisplus.core.assist.ISqlRunner;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lin.stockservice.entity.Stock;
import com.lin.stockservice.mapper.StockMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/stock")
public class StockController {
    @Autowired
    private StockMapper stockMapper;

    @Autowired
    private StringRedisTemplate redisTemplate; // ★★★ 1. 注入 Redis 工具类

    @Autowired
    private RedissonClient redissonClient;

    // 查询库存接口
    @RequestMapping("/deduct/{commodityCode}/{count}")
    public String deduct(@PathVariable("commodityCode") String commodityCode,
                         @PathVariable("count") int count) {

        String cacheKey = "stock:" + commodityCode;//为什么需要cacheKey 因为后面要删除缓存
        // 定义锁的 key，每个商品一把锁，互不影响
        // 比如商品 1001 的锁叫 "lock:product:1001"
        String lockKey = "lock:product:" + commodityCode;

        // ★★★ 2. 获取锁对象 ★★★
        RLock lock = redissonClient.getLock(lockKey);

        try {
            // ★★★ 3. 尝试加锁 ★★★
            // tryLock(等待时间, 锁自动释放时间, 时间单位)
            // 这里：尝试加锁，如果被人占了就等 10秒；拿到锁后，30秒自动过期(防止死锁)
            boolean isLocked = lock.tryLock(10, 30, TimeUnit.SECONDS);

            if (isLocked) {
                System.out.println("🔒 [Redisson] 成功获取锁，开始扣减库存...");

                // ============ 下面是原来的业务逻辑 ============

                // A. 查库存
                QueryWrapper<Stock> wrapper = new QueryWrapper<>();
                wrapper.eq("commodity_code", commodityCode);
                Stock stock = stockMapper.selectOne(wrapper);

                // B. 判断并扣减
                if (stock != null && stock.getCount() >= count) {
                    stock.setCount(stock.getCount() - count);
                    stockMapper.updateById(stock);
                    System.out.println("✅ 数据库库存已扣减");

                    // C. 删缓存
                    redisTemplate.delete(cacheKey);

                    return "扣减成功，剩余库存：" + stock.getCount();
                } else {
                    System.out.println("❌ 库存不足");
                    return "库存不足";
                }
                // ============ 业务逻辑结束 ============

            } else {
                // 如果等了 10秒 还没拿到锁（比如前面排队的人太多了）
                return "系统繁忙，请稍后再试";
            }

        } catch (InterruptedException e) {
            e.printStackTrace();
            return "系统异常";
        } finally {
            // ★★★ 4. 无论成功失败，一定要解锁！ ★★★
            // 只有自己加的锁，自己才能解 (isHeldByCurrentThread)
            if (lock.isLocked() && lock.isHeldByCurrentThread()) {
                lock.unlock();
                System.out.println("🔓 [Redisson] 锁已释放");
            }
        }
    }
}
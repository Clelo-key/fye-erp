package cn.fye.framework.idempotent.config;

import cn.fye.framework.idempotent.core.aop.IdempotentAspect;
import cn.fye.framework.idempotent.core.keyresolver.impl.DefaultIdempotentKeyResolver;
import cn.fye.framework.idempotent.core.keyresolver.impl.ExpressionIdempotentKeyResolver;
import cn.fye.framework.idempotent.core.keyresolver.IdempotentKeyResolver;
import cn.fye.framework.idempotent.core.keyresolver.impl.UserIdempotentKeyResolver;
import cn.fye.framework.idempotent.core.redis.IdempotentRedisDAO;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import cn.fye.framework.redis.config.CliRedisAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;

@AutoConfiguration(after = CliRedisAutoConfiguration.class)
public class CliIdempotentConfiguration {

    @Bean
    public IdempotentAspect idempotentAspect(List<IdempotentKeyResolver> keyResolvers, IdempotentRedisDAO idempotentRedisDAO) {
        return new IdempotentAspect(keyResolvers, idempotentRedisDAO);
    }

    @Bean
    public IdempotentRedisDAO idempotentRedisDAO(StringRedisTemplate stringRedisTemplate) {
        return new IdempotentRedisDAO(stringRedisTemplate);
    }

    // ========== 各种 IdempotentKeyResolver Bean ==========

    @Bean
    public DefaultIdempotentKeyResolver defaultIdempotentKeyResolver() {
        return new DefaultIdempotentKeyResolver();
    }

    @Bean
    public UserIdempotentKeyResolver userIdempotentKeyResolver() {
        return new UserIdempotentKeyResolver();
    }

    @Bean
    public ExpressionIdempotentKeyResolver expressionIdempotentKeyResolver() {
        return new ExpressionIdempotentKeyResolver();
    }

}

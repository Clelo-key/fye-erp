package cn.fye.module.system.framework.web.config;

import java.util.concurrent.TimeUnit;

import cn.fye.framework.swagger.config.CliSwaggerAutoConfiguration;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * system 模块的 web 组件的 Configuration
 *
 * @author 开源
 */
@Configuration(proxyBeanMethods = false)
public class SystemWebConfiguration {

    @Bean
    public WebClient webClient(WebClient.Builder builder) {
        return builder.build();
    }

    @Bean
    public Cache<String, byte[]> tileCache() {
        return Caffeine.newBuilder()
                .maximumSize(50_000) // 防止OOM
                .expireAfterWrite(1, TimeUnit.HOURS) // 地图瓦片缓存1小时
                .build();
    }

    @Bean
    public Cache<String, String> searchCache() {
        return Caffeine.newBuilder()
                .maximumSize(10_000)
                .expireAfterWrite(1, TimeUnit.MINUTES) // 搜索短缓存
                .build();
    }

    /**
     * system 模块的 API 分组
     */
    @Bean
    public GroupedOpenApi systemGroupedOpenApi() {
        return CliSwaggerAutoConfiguration.buildGroupedOpenApi("system");
    }

}

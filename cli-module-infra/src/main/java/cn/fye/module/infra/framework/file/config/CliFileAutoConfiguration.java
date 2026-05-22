package cn.fye.module.infra.framework.file.config;

import cn.fye.module.infra.framework.file.core.client.FileClientFactory;
import cn.fye.module.infra.framework.file.core.client.FileClientFactoryImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 文件配置类
 *
 * @author 开源
 */
@Configuration(proxyBeanMethods = false)
public class CliFileAutoConfiguration {

    @Bean
    public FileClientFactory fileClientFactory() {
        return new FileClientFactoryImpl();
    }

}

package cn.fye.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
/**
 * 项目的启动类
 */
@SuppressWarnings("SpringComponentScan") // 忽略 IDEA 无法识别 ${cli.info.base-package}
@SpringBootApplication(scanBasePackages = {"${cli.info.base-package}.server","${cli.info.base-package}.module"})
public class CliServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(CliServerApplication.class, args);
//        new SpringApplicationBuilder(CliServerApplication.class)
//                .applicationStartup(new BufferingApplicationStartup(20480))
//                .run(args);
    }

}

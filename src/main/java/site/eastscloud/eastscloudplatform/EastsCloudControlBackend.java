package site.eastscloud.eastscloudplatform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

@SpringBootApplication
@EnableFeignClients(basePackages = { "site.eastscloud" })
@ComponentScan(basePackages = { "site.eastscloud" })
@EnableDiscoveryClient
@EnableWebMvc
public class EastsCloudControlBackend {

    public static void main(String[] args) {
        SpringApplication.run(EastsCloudControlBackend.class, args);
    }

}

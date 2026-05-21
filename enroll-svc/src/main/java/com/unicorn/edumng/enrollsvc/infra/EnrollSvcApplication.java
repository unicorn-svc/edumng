package com.unicorn.edumng.enrollsvc.infra;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * enroll-svc 애플리케이션 진입점
 *
 * <p>수강신청·입금 매칭·확정·환불·수강생 CRM을 담당하는 Clean Architecture 서비스</p>
 *
 * <p>포트: 8080</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@SpringBootApplication(scanBasePackages = "com.unicorn.edumng.enrollsvc")
@EnableJpaAuditing
@EnableScheduling
@EnableFeignClients(basePackages = "com.unicorn.edumng.enrollsvc.infra.gateway")
public class EnrollSvcApplication {

    public static void main(String[] args) {
        SpringApplication.run(EnrollSvcApplication.class, args);
    }
}

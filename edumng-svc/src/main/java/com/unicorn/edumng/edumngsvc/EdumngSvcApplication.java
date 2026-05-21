package com.unicorn.edumng.edumngsvc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * edumng-svc 메인 애플리케이션
 *
 * <p>강사 온보딩·강좌·Zoom·출결·수료·구독·알림·콕핏·Saga 통합 관리 서비스.</p>
 * <p>Layered Architecture 기반, 포트 8081.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@SpringBootApplication
@EnableJpaAuditing
@EnableFeignClients
@EnableScheduling
public class EdumngSvcApplication {

    public static void main(String[] args) {
        SpringApplication.run(EdumngSvcApplication.class, args);
    }
}

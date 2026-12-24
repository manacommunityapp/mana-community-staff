package com.manacommunity.staff;

import com.manacommunity.common.exception.GlobalExceptionHandler;
import com.manacommunity.common.util.SecurityErrorWriter;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@ComponentScan(basePackages = {
        "com.manacommunity.staff",
        "com.manacommunity.common.security"
})
@EntityScan(basePackages = {
        "com.manacommunity.staff.entity",
        "com.manacommunity.common.model",
        "com.manacommunity.common.user.model"
})
@EnableJpaRepositories(basePackages = {
        "com.manacommunity.staff.repository",
        "com.manacommunity.common.repository",
        "com.manacommunity.common.user.repository"
})
@Import(GlobalExceptionHandler.class)
public class StaffApplication {

    public static void main(String[] args) {
        SpringApplication.run(StaffApplication.class, args);
    }

    @Bean
    public SecurityErrorWriter securityErrorWriter() {
        return new SecurityErrorWriter();
    }
}

package com.isdox.back;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class IsDoxBackApplication {

	public static void main(String[] args) {
		SpringApplication.run(IsDoxBackApplication.class, args);
	}
}

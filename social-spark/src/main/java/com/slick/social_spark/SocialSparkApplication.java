package com.slick.social_spark;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SocialSparkApplication {

	public static void main(String[] args) {
		SpringApplication.run(SocialSparkApplication.class, args);
	}

}

package com.hoseo.lol_ai_coach;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class LolAiCoachApplication {

	public static void main(String[] args) {
		SpringApplication.run(LolAiCoachApplication.class, args);
	}

}

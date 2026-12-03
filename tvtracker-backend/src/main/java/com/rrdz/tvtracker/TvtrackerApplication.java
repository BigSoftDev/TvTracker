package com.rrdz.tvtracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class TvtrackerApplication {

	public static void main(String[] args) {
		SpringApplication.run(TvtrackerApplication.class, args);
	}

}

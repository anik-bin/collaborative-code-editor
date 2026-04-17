package com.coweave.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CoweaveBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(CoweaveBackendApplication.class, args);
	}

}

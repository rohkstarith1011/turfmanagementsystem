package com.crimsonlogic.turfmanagementsystem;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class TurfmanagementsystemApplication {

	public static void main(String[] args) {
		SpringApplication.run(TurfmanagementsystemApplication.class, args);
	}

}

package com.ong.se;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SeBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(SeBackendApplication.class, args);
	}

}

// Point d'entree Spring Boot de l'application backend S&E.
package com.ong.se;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class SeBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(SeBackendApplication.class, args);
	}

}

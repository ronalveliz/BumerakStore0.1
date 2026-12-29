package com.BumerakStore.Backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BackendApplication {

	public static void main(String[] args) {
		if ("prod".equals(System.getenv("SPRING_PROFILES_ACTIVE"))) {
			RenderDatabase.properties(System.getenv("DATABASE_URL"), System.getenv("FLYWAY_DATABASE_URL"))
					.forEach(System::setProperty);
		}
		SpringApplication.run(BackendApplication.class, args);
	}

}

package com.stream.stream;

import com.stream.stream.enums.Department;
import jakarta.annotation.PostConstruct;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.function.Function;
import java.util.stream.Collectors;

@SpringBootApplication
@EnableAspectJAutoProxy
@EnableScheduling
@EnableCaching
public class StreamApplication {
	@PostConstruct
	public void started() {
		// Set the default timezone to PST
		TimeZone.setDefault(TimeZone.getTimeZone("PST"));
	}

	public static void main(String[] args) {


		SpringApplication.run(StreamApplication.class, args);
	}

}

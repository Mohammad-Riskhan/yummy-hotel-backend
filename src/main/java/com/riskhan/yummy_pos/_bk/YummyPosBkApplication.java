package com.riskhan.yummy_pos._bk;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class YummyPosBkApplication {

	public static void main(String[] args) {
		SpringApplication.run(YummyPosBkApplication.class, args);
	}

}

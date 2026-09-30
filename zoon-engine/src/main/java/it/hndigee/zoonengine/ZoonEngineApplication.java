package it.hndigee.zoonengine;

import io.mongock.runner.springboot.EnableMongock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@EnableMongock
public class ZoonEngineApplication {

    public static void main(String[] args) {
        SpringApplication.run(ZoonEngineApplication.class, args);
    }

}

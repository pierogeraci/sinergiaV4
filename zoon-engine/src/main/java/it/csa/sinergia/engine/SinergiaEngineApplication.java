package it.csa.sinergia.engine;

import io.mongock.runner.springboot.EnableMongock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@EnableMongock
public class SinergiaEngineApplication {

    public static void main(String[] args) {
        SpringApplication.run(SinergiaEngineApplication.class, args);
    }

}

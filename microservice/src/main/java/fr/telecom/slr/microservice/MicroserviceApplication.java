package fr.telecom.slr.microservice;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@SpringBootApplication
@RestController
public class MicroserviceApplication {

    private static final Logger LOGGER = LoggerFactory.getLogger(MicroserviceApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(MicroserviceApplication.class, args);
    }

    @GetMapping("/hello")
    public String hello(@RequestParam(value = "name", defaultValue = "World") String name) {
        return String.format("Hello %s!", name);
    }

    @Bean
    CommandLineRunner callGreeting(RestClient.Builder builder) {
        return args -> {
            Greeting greeting = builder.build()
                    .get()
                    .uri("http://localhost:8081/greeting?name=Client")
                    .retrieve()
                    .body(Greeting.class);
            LOGGER.info("Received: {}", greeting);
        };
    }

}



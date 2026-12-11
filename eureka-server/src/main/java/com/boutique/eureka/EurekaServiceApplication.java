
package com.boutique.eureka;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer
public class EurekaServiceApplication {

    public static void main(String[] args) {

        SpringApplication.run(EurekaServiceApplication.class, args);
    }
}
//À quoi sert @EnableEurekaServer ?
//
//Cette annotation active le serveur Eureka. C’est elle qui transforme notre application Spring Boot en registre de découverte des microservices.
package com.grupob.banquito.recaudacion;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.modulith.Modulithic;
import org.springframework.scheduling.annotation.EnableScheduling;

@Modulithic(systemName = "RecaudacionCobro")
@EnableScheduling
@SpringBootApplication
public class RecaudacionApplication {

    public static void main(String[] args) {
        SpringApplication.run(RecaudacionApplication.class, args);
    }
}

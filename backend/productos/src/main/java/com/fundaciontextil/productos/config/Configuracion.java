package com.fundaciontextil.productos.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Configuracion {

    @Bean
    public Clock reloj() {
        return Clock.systemUTC();
    }
}

package com.grupob.banquito.recaudacion.acceso.internal;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AccesoWebConfiguracion implements WebMvcConfigurer {

    private final AccesoRolInterceptor accesoRolInterceptor;

    public AccesoWebConfiguracion(AccesoRolInterceptor accesoRolInterceptor) {
        this.accesoRolInterceptor = accesoRolInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        registro.addInterceptor(accesoRolInterceptor)
                .addPathPatterns("/api/**");
    }
}

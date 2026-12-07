package com.manuel.vigicontrol.config;

import com.manuel.vigicontrol.user.enums.RoleName;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    /**
     * En los query params (?role=...) acepta igual que en el JSON
     * "VIGILANTE" o "ROLE_VIGILANTE", sin distinguir mayúsculas.
     */
    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(String.class, RoleName.class, (Converter<String, RoleName>) RoleName::fromJson);
    }
}

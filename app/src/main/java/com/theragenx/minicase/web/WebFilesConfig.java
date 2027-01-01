package com.theragenx.minicase.web;

import com.theragenx.minicase.shared.config.ExerciseFiles;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Serves the files of {@code web/} under {@code /web/}. */
@Configuration
class WebFilesConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/web/**")
                .addResourceLocations(ExerciseFiles.webDir().toUri().toString())
                .setCachePeriod(0);
    }
}

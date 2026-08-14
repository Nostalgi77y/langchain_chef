package com.aichef.config;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;
@Configuration public class WebConfig implements WebMvcConfigurer{
 @Override public void addResourceHandlers(ResourceHandlerRegistry registry){registry.addResourceHandler("/generated-images/**").addResourceLocations("file:./data/images/");}
}

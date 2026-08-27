package com.aichef.config;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;
@Configuration public class WebConfig implements WebMvcConfigurer{
 private final ServiceTokenInterceptor serviceTokenInterceptor;
 public WebConfig(ServiceTokenInterceptor serviceTokenInterceptor){this.serviceTokenInterceptor=serviceTokenInterceptor;}
 @Override public void addResourceHandlers(ResourceHandlerRegistry registry){registry.addResourceHandler("/generated-images/**").addResourceLocations("file:./data/images/");}
 @Override public void addInterceptors(InterceptorRegistry registry){registry.addInterceptor(serviceTokenInterceptor).addPathPatterns("/api/chef/**","/api/conversations/**","/api/images/**");}
}

package com.banking.paymentservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;

@Configuration 
public class CrossConfig {
    @Value("${razorpay.key-id}")
    private String keyId;
    @Value("${razorpay.key-secret}")
    private String keySecret;
    @Bean
    public RazorpayClient razorpayClient() throws RazorpayException {
        return new RazorpayClient(keyId, keySecret);
    }
    @Bean 
    public WebMvcConfigurer corsConfigurer(){

        return new WebMvcConfigurer() {
            @Override 
            public void addCorsMappings(CorsRegistry registry){
                registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:5500")
                .allowedMethods("GET","POST","PUT","DELETE")
                .allowedHeaders("*");
            }
        
    };
    }

}
 
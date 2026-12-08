package com.shopflow.order.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.webservices.client.WebServiceTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.transport.http.HttpUrlConnectionMessageSender;

import java.time.Duration;

@Configuration
public class SoapClientConfig {
    @Bean
    public Jaxb2Marshaller paymentMarshaller() {
        Jaxb2Marshaller m = new Jaxb2Marshaller();
        m.setContextPath("com.shopflow.order.soap.gen");   // XJC classes generated from payment.xsd
        return m;
    }

    @Bean
    public WebServiceTemplate paymentWebServiceTemplate(WebServiceTemplateBuilder builder, Jaxb2Marshaller marshaller,
                                                        @Value("${payment.soap.url}") String url,
                                                        @Value("${payment.soap.timeout-ms}") long timeoutMs) {
        // Explicit timeouts on the network call (connect + read)
        HttpUrlConnectionMessageSender sender = new HttpUrlConnectionMessageSender();
        sender.setConnectionTimeout(Duration.ofMillis(timeoutMs));
        sender.setReadTimeout(Duration.ofMillis(timeoutMs));
        return builder.setMarshaller(marshaller).setUnmarshaller(marshaller).setDefaultUri(url)
                .messageSenders(sender)
                .build();
    }
}

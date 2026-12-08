package com.shopflow.payment.config;

import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.config.annotation.EnableWs;
import org.springframework.ws.transport.http.MessageDispatcherServlet;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

@EnableWs
@Configuration
public class WebServiceConfig {
    public static final String NAMESPACE = "http://shopflow.example.com/payments";

    @Bean
    public ServletRegistrationBean<MessageDispatcherServlet> messageDispatcherServlet(ApplicationContext ctx) {
        MessageDispatcherServlet servlet = new MessageDispatcherServlet();
        servlet.setApplicationContext(ctx);
        servlet.setTransformWsdlLocations(true);
        return new ServletRegistrationBean<>(servlet, "/ws/*");
    }

    @Bean
    public XsdSchema paymentsSchema() { return new SimpleXsdSchema(new ClassPathResource("xsd/payment.xsd")); }

    /** The WSDL is GENERATED from the XSD: http://host:8083/ws/payments.wsdl */
    @Bean(name = "payments")
    public DefaultWsdl11Definition paymentsWsdl(XsdSchema paymentsSchema) {
        DefaultWsdl11Definition d = new DefaultWsdl11Definition();
        d.setPortTypeName("PaymentsPort");
        d.setLocationUri("/ws");
        d.setTargetNamespace(NAMESPACE);
        d.setSchema(paymentsSchema);
        return d;
    }
}

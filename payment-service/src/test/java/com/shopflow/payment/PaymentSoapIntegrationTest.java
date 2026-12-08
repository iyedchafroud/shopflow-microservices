package com.shopflow.payment;

import com.shopflow.payment.soap.gen.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.client.SoapFaultClientException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/** SOAP integration test: real HTTP/XML request on /ws, also checks the SOAP Fault. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.datasource.url=jdbc:h2:mem:pay", "spring.jpa.hibernate.ddl-auto=create-drop"})
class PaymentSoapIntegrationTest {
    @LocalServerPort int port;
    WebServiceTemplate template;

    @BeforeEach void setUp() throws Exception {
        Jaxb2Marshaller m = new Jaxb2Marshaller();
        m.setContextPath("com.shopflow.payment.soap.gen");
        m.afterPropertiesSet();
        template = new WebServiceTemplate();
        template.setMarshaller(m);
        template.setUnmarshaller(m);
        template.setDefaultUri("http://localhost:" + port + "/ws");
    }

    private ProcessPaymentRequest req(long orderId, String amount, String card) {
        ProcessPaymentRequest r = new ProcessPaymentRequest();
        r.setOrderId(orderId); r.setAmount(new BigDecimal(amount)); r.setCardNumber(card);
        return r;
    }

    @Test void processThenGetStatus() {
        ProcessPaymentResponse p = (ProcessPaymentResponse) template.marshalSendAndReceive(req(100, "25.00", "4111111111111111"));
        assertEquals("APPROVED", p.getStatus());
        GetPaymentStatusRequest g = new GetPaymentStatusRequest();
        g.setPaymentId(p.getPaymentId());
        GetPaymentStatusResponse s = (GetPaymentStatusResponse) template.marshalSendAndReceive(g);
        assertEquals(100L, s.getOrderId());
    }
    @Test void invalidAmountReturnsSoapFault() {
        assertThrows(SoapFaultClientException.class, () -> template.marshalSendAndReceive(req(101, "-5", "4111111111111111")));
    }
}

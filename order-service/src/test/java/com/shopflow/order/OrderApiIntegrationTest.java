package com.shopflow.order;

import com.shopflow.order.client.InventoryClient;
import com.shopflow.order.client.PaymentClient;
import com.shopflow.order.client.PaymentResult;
import com.shopflow.order.client.ReservedItem;
import com.shopflow.order.exception.ServiceUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** REST integration test (MockMvc + real H2 database); the gRPC/SOAP clients are mocked. */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:orders", "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa", "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
class OrderApiIntegrationTest {
    @Autowired MockMvc mvc;
    @MockBean InventoryClient inventory;
    @MockBean PaymentClient payment;

    static final String VALID = """
            {"customerName":"Alice","productId":1,"quantity":2,"cardNumber":"4111111111111111"}""";

    @Test void createOrderReturns201WithLocation() throws Exception {
        when(inventory.reserve(1L, 2)).thenReturn(new ReservedItem(1L, "Laptop", 1000, 8));
        when(payment.charge(anyLong(), any(), anyString())).thenReturn(new PaymentResult("p1", "APPROVED"));
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }
    @Test void invalidBodyReturns400WithFieldErrors() throws Exception {
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerName\":\"\",\"productId\":1,\"quantity\":0,\"cardNumber\":\"12\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.quantity").exists());
    }
    @Test void unknownOrderReturns404() throws Exception {
        mvc.perform(get("/api/v1/orders/424242")).andExpect(status().isNotFound());
    }
    @Test void inventoryDownReturns503() throws Exception {
        when(inventory.reserve(anyLong(), anyInt())).thenThrow(new ServiceUnavailableException("down", null));
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isServiceUnavailable());
    }
}

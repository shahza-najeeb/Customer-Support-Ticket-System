package com.shahza.tickets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest @AutoConfigureMockMvc
class AuthFlowTest {
  @Autowired MockMvc mvc;
  @Test void registerLoginAndCreateTicket() throws Exception {
    String body = "{\"name\":\"Test User\",\"email\":\"test@demo.local\",\"password\":\"Password123!\"}";
    String response = mvc.perform(post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.role").value("CUSTOMER"))
        .andReturn().getResponse().getContentAsString();
    String token = response.split("\"token\":\"")[1].split("\"")[0];
    mvc.perform(post("/api/tickets").header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"Order not delivered\",\"description\":\"My order delivery is late and tracking stopped\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.category").value("ORDER"));
    mvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
  }
}

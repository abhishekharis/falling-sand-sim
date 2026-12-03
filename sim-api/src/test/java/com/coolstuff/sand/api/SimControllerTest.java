package com.coolstuff.sand.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SimControllerTest {
    @Autowired MockMvc mockMvc;

    @Test
    void getGridReturnsSnapshot() throws Exception {
        mockMvc.perform(get("/api/grid"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.width").value(128));
    }

    @Test
    void placeParticleOutOfBoundsReturns400() throws Exception {
        mockMvc.perform(post("/api/particles").contentType(MediaType.APPLICATION_JSON)
                .content("{\"x\":-1,\"y\":0,\"type\":\"SAND\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void placeParticleUnknownTypeReturns400() throws Exception {
        mockMvc.perform(post("/api/particles").contentType(MediaType.APPLICATION_JSON)
                .content("{\"x\":1,\"y\":1,\"type\":\"LAVA\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void placeParticleWithoutXReturns400() throws Exception {
        mockMvc.perform(post("/api/particles").contentType(MediaType.APPLICATION_JSON)
                .content("{\"y\":0,\"type\":\"SAND\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void placeParticleWithNullYReturns400() throws Exception {
        mockMvc.perform(post("/api/particles").contentType(MediaType.APPLICATION_JSON)
                .content("{\"x\":1,\"y\":null,\"type\":\"SAND\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void placeParticleTypeIsCaseInsensitiveWhateverTheDefaultLocale() throws Exception {
        Locale original = Locale.getDefault();
        Locale originalDisplay = Locale.getDefault(Locale.Category.DISPLAY);
        Locale originalFormat = Locale.getDefault(Locale.Category.FORMAT);
        Locale.setDefault(Locale.forLanguageTag("tr-TR")); // locale-sensitive "fire".toUpperCase() is "FİRE"
        try {
            mockMvc.perform(post("/api/particles").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"x\":1,\"y\":1,\"type\":\"fire\"}"))
                .andExpect(status().isNoContent());
        } finally {
            Locale.setDefault(original);
            Locale.setDefault(Locale.Category.DISPLAY, originalDisplay);
            Locale.setDefault(Locale.Category.FORMAT, originalFormat);
        }
    }

    @Test
    void placeAndResetReturn204() throws Exception {
        mockMvc.perform(post("/api/particles").contentType(MediaType.APPLICATION_JSON)
                .content("{\"x\":1,\"y\":1,\"type\":\"SAND\"}"))
            .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/reset")).andExpect(status().isNoContent());
    }
}

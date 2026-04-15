package com.xyz.moviebooking;

import com.xyz.moviebooking.model.Movie;
import com.xyz.moviebooking.repository.MovieRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
public class BookingWorkflowTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MovieRepository movieRepository;

    @Test
    @org.springframework.security.test.context.support.WithMockUser
    public void testBrowseMovies() throws Exception {
        // Setup mock data
        Movie movie = Movie.builder()
                .id(UUID.randomUUID())
                .title("Test Movie")
                .language("English")
                .genre("Action")
                .isActive(true)
                .releaseDate(LocalDate.now())
                .durationMinutes(120)
                .build();

        when(movieRepository.findByIsActive(anyBoolean())).thenReturn(List.of(movie));

        // Execute and Verify
        mockMvc.perform(get("/api/v1/customer/movies")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].title").value("Test Movie"));

        System.out.println("TEST PASSED: testBrowseMovies executed successfully!");
    }
}

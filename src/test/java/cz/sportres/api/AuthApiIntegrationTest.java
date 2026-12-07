package cz.sportres.api;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

class AuthApiIntegrationTest extends AbstractApiIntegrationTest {

    @Test
    void registerCreatesUserAndReturnsToken() throws Exception {
        mockMvc.perform(json(post("/api/auth/register"), """
                        {"email": "Novy@Test.cz", "password": "tajneheslo1", "fullName": "Nový Uživatel"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token", not(emptyOrNullString())))
                .andExpect(jsonPath("$.tokenType", is("Bearer")))
                .andExpect(jsonPath("$.user.email", is("novy@test.cz")))
                .andExpect(jsonPath("$.user.role", is("USER")));
    }

    @Test
    void registerWithExistingEmailReturns409() throws Exception {
        mockMvc.perform(json(post("/api/auth/register"), """
                        {"email": "user@test.cz", "password": "tajneheslo1", "fullName": "Duplicitní"}"""))
                .andExpect(status().isConflict());
    }

    @Test
    void registerWithInvalidPayloadReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(json(post("/api/auth/register"), """
                        {"email": "neni-email", "password": "123"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists())
                .andExpect(jsonPath("$.errors.fullName").exists());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mockMvc.perform(json(post("/api/auth/login"), "{not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginReturnsTokenUsableForProtectedEndpoint() throws Exception {
        String response = mockMvc.perform(json(post("/api/auth/login"), """
                        {"email": "user@test.cz", "password": "%s"}""".formatted(PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(response, "$.token");

        mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email", is("user@test.cz")));
    }

    @Test
    void loginWithWrongPasswordReturns401() throws Exception {
        mockMvc.perform(json(post("/api/auth/login"), """
                        {"email": "user@test.cz", "password": "spatne-heslo"}"""))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.status", is(401)));
    }

    @Test
    void protectedEndpointWithInvalidTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer neplatny.token.xyz"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userListIsForbiddenForRegularUser() throws Exception {
        mockMvc.perform(get("/api/users").with(as(user)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)));
    }

    @Test
    void adminCanPageThroughUsers() throws Exception {
        mockMvc.perform(get("/api/users?page=0&size=1").with(as(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()", is(1)))
                .andExpect(jsonPath("$.totalElements", is(2)))
                .andExpect(jsonPath("$.totalPages", is(2)));
    }
}


package com.icms.auth.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockCookie;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.icms.auth.config.SecurityConfig;
import com.icms.auth.dto.AuthResult;
import com.icms.auth.dto.LoginResponse;
import com.icms.auth.entity.Role;
import com.icms.auth.exception.GlobalExceptionHandler;
import com.icms.auth.exception.InvalidRefreshTokenException;
import com.icms.auth.exception.RefreshTokenReuseException;
import com.icms.auth.exception.UserDisabledException;
import com.icms.auth.security.JwtAuthenticationFilter;
import com.icms.auth.security.JwtService;
import com.icms.auth.service.AuthServiceImpl;

import jakarta.servlet.http.Cookie;

@WebMvcTest(controllers = AuthController.class)
@AutoConfigureMockMvc
@Import({ SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class })
class AuthControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AuthServiceImpl authService;

	@MockitoBean
	private JwtService jwtService;

	private static final String REFRESH_ENDPOINT = "/api/auth/refresh";

	@Test
	void refreshReturnsNewAccessTokenAndRefreshCookie() throws Exception {

		LoginResponse loginResponse = new LoginResponse("new-access-token", "Bearer", 1L, "customer@example.com",
				Role.CUSTOMER);

		AuthResult authResult = new AuthResult(loginResponse, "new-refresh-token", LocalDateTime.now().plusDays(7));

		when(authService.refresh("old-refresh-token")).thenReturn(authResult);

		MvcResult csrfResult = mockMvc
				.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/auth/csrf"))
				.andExpect(status().isNoContent()).andReturn();

		Cookie xsrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");

		assert xsrfCookie != null;

		mockMvc.perform(
				post(REFRESH_ENDPOINT).cookie(new MockCookie("refreshToken", "old-refresh-token")).cookie(xsrfCookie)
						.header("X-XSRF-TOKEN", xsrfCookie.getValue()).contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").value("new-access-token"))
				.andExpect(jsonPath("$.tokenType").value("Bearer")).andExpect(jsonPath("$.userId").value(1))
				.andExpect(jsonPath("$.email").value("customer@example.com"))
				.andExpect(jsonPath("$.role").value("CUSTOMER")).andExpect(header().exists("Set-Cookie"));

		verify(authService).refresh("old-refresh-token");
	}

	@Test
	void refreshWithoutRefreshCookieReturnsUnauthorized() throws Exception {

		MvcResult csrfResult = mockMvc
				.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/auth/csrf"))
				.andExpect(status().isNoContent()).andReturn();

		Cookie xsrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");

		mockMvc.perform(post(REFRESH_ENDPOINT).cookie(xsrfCookie).header("X-XSRF-TOKEN", xsrfCookie.getValue()))
				.andExpect(status().isUnauthorized());

		verifyNoInteractions(authService);
	}

	@Test
	void refreshWithInvalidTokenReturnsUnauthorized() throws Exception {

		when(authService.refresh("invalid-refresh-token")).thenThrow(new InvalidRefreshTokenException());

		MvcResult csrfResult = mockMvc
				.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/auth/csrf"))
				.andExpect(status().isNoContent()).andReturn();

		Cookie xsrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");

		mockMvc.perform(post(REFRESH_ENDPOINT).cookie(new MockCookie("refreshToken", "invalid-refresh-token"))
				.cookie(xsrfCookie).header("X-XSRF-TOKEN", xsrfCookie.getValue())).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error").value("Invalid or expired refresh token"));

		verify(authService).refresh("invalid-refresh-token");
	}

	@Test
	void refreshWithReusedTokenReturnsUnauthorized() throws Exception {

		when(authService.refresh("reused-refresh-token")).thenThrow(new RefreshTokenReuseException());

		MvcResult csrfResult = mockMvc
				.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/auth/csrf"))
				.andExpect(status().isNoContent()).andReturn();

		Cookie xsrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");

		mockMvc.perform(post(REFRESH_ENDPOINT).cookie(new MockCookie("refreshToken", "reused-refresh-token"))
				.cookie(xsrfCookie).header("X-XSRF-TOKEN", xsrfCookie.getValue())).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error").value("Refresh token reuse detected. Please log in again."));

		verify(authService).refresh("reused-refresh-token");
	}

	@Test
	void refreshForDisabledUserReturnsForbidden() throws Exception {

		when(authService.refresh("disabled-user-refresh-token")).thenThrow(new UserDisabledException());

		MvcResult csrfResult = mockMvc
				.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/auth/csrf"))
				.andExpect(status().isNoContent()).andReturn();

		Cookie xsrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");

		mockMvc.perform(post(REFRESH_ENDPOINT).cookie(new MockCookie("refreshToken", "disabled-user-refresh-token"))
				.cookie(xsrfCookie).header("X-XSRF-TOKEN", xsrfCookie.getValue())).andExpect(status().isForbidden())
				.andExpect(jsonPath("$.error").value("User account is disabled"));

		verify(authService).refresh("disabled-user-refresh-token");
	}
	
	@Test
	void logoutWithRefreshCookieReturnsNoContentAndClearsCookie() throws Exception {

	    MvcResult csrfResult = mockMvc.perform(
	                    org.springframework.test.web.servlet.request.MockMvcRequestBuilders
	                            .get("/api/auth/csrf")
	            )
	            .andExpect(status().isNoContent())
	            .andReturn();

	    Cookie xsrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");

	    mockMvc.perform(post("/api/auth/logout")
	                    .cookie(new MockCookie("refreshToken", "valid-refresh-token"))
	                    .cookie(xsrfCookie)
	                    .header("X-XSRF-TOKEN", xsrfCookie.getValue()))
	            .andExpect(status().isNoContent())
	            .andExpect(header().string(
	                    "Set-Cookie",
	                    org.hamcrest.Matchers.allOf(
	                            org.hamcrest.Matchers.containsString("refreshToken="),
	                            org.hamcrest.Matchers.containsString("Max-Age=0"),
	                            org.hamcrest.Matchers.containsString("HttpOnly"),
	                            org.hamcrest.Matchers.containsString("SameSite=Lax"),
	                            org.hamcrest.Matchers.containsString("Path=/api/auth")
	                    )
	            ));

	    verify(authService).logout("valid-refresh-token");
	}

	@Test
	void logoutWithoutRefreshCookieReturnsNoContent() throws Exception {

	    MvcResult csrfResult = mockMvc.perform(
	                    org.springframework.test.web.servlet.request.MockMvcRequestBuilders
	                            .get("/api/auth/csrf")
	            )
	            .andExpect(status().isNoContent())
	            .andReturn();

	    Cookie xsrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");

	    mockMvc.perform(post("/api/auth/logout")
	                    .cookie(xsrfCookie)
	                    .header("X-XSRF-TOKEN", xsrfCookie.getValue()))
	            .andExpect(status().isNoContent());

	    verify(authService).logout(null);
	}

	@Test
	void logoutWithoutCsrfTokenReturnsForbidden() throws Exception {

	    mockMvc.perform(post("/api/auth/logout")
	                    .cookie(new MockCookie("refreshToken", "valid-refresh-token")))
	            .andExpect(status().isForbidden());

	    verifyNoInteractions(authService);
	}

}

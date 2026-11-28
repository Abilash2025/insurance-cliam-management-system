package com.icms.auth.service;

import com.icms.auth.dto.AuthResult;
import com.icms.auth.dto.LoginRequest;
import com.icms.auth.dto.LoginResponse;
import com.icms.auth.dto.RegisterRequest;
import com.icms.auth.dto.RegisterResponse;
import com.icms.auth.entity.Role;
import com.icms.auth.entity.User;
import com.icms.auth.exception.CustomerLinkPendingException;
import com.icms.auth.exception.EmailAlreadyExistsException;
import com.icms.auth.exception.InvalidCredentialsException;
import com.icms.auth.exception.InvalidRefreshTokenException;
import com.icms.auth.exception.UserDisabledException;
import com.icms.auth.repository.UserRepository;
import com.icms.auth.security.JwtService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;
    
    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private AuthServiceImpl authService;
    
    @Mock
    private JwtService jwtService;


    @Test
    void registerSuccessfully() {

        RegisterRequest request = new RegisterRequest();

        request.setEmail("Customer@Gmail.com");
        request.setPassword("Password@123");

        when(userRepository.existsByEmail("customer@gmail.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password@123"))
                .thenReturn("hashed-password");

        User savedUser = new User();

        savedUser.setId(1L);
        savedUser.setEmail("customer@gmail.com");
        savedUser.setPasswordHash("hashed-password");
        savedUser.setRole(Role.CUSTOMER);
        savedUser.setCustomerId(25L);
        savedUser.setEnabled(true);

        when(userRepository.save(any(User.class)))
                .thenReturn(savedUser);

        RegisterResponse response = authService.register(request);

        assertNotNull(response);

        assertEquals(1L, response.getId());
        assertEquals("customer@gmail.com", response.getEmail());
        assertEquals(Role.CUSTOMER, response.getRole());
        assertTrue(response.isEnabled());

        verify(userRepository)
                .existsByEmail("customer@gmail.com");

        verify(passwordEncoder)
                .encode("Password@123");

        verify(userRepository)
                .save(any(User.class));
    }


    @Test
    void registerNormalizesEmailBeforeSaving() {

        RegisterRequest request = new RegisterRequest();

        request.setEmail("  Customer@Gmail.COM  ");
        request.setPassword("Password@123");

        when(userRepository.existsByEmail("customer@gmail.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password@123"))
                .thenReturn("hashed-password");

        User savedUser = new User();

        savedUser.setId(1L);
        savedUser.setEmail("customer@gmail.com");
        savedUser.setPasswordHash("hashed-password");
        savedUser.setRole(Role.CUSTOMER);
        savedUser.setCustomerId(25L);
        savedUser.setEnabled(true);

        when(userRepository.save(any(User.class)))
                .thenReturn(savedUser);

        authService.register(request);

        verify(userRepository)
                .existsByEmail("customer@gmail.com");

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository)
                .save(userCaptor.capture());

        User capturedUser = userCaptor.getValue();

        assertEquals(
                "customer@gmail.com",
                capturedUser.getEmail()
        );
    }


    @Test
    void registerThrowsExceptionWhenEmailAlreadyExists() {

        RegisterRequest request = new RegisterRequest();

        request.setEmail("customer@gmail.com");
        request.setPassword("Password@123");

        when(userRepository.existsByEmail("customer@gmail.com"))
                .thenReturn(true);

        assertThrows(
                EmailAlreadyExistsException.class,
                () -> authService.register(request)
        );

        verify(userRepository)
                .existsByEmail("customer@gmail.com");

        verify(passwordEncoder, never())
                .encode(anyString());

        verify(userRepository, never())
                .save(any(User.class));
    }


    @Test
    void registerAlwaysCreatesCustomerRole() {

        RegisterRequest request = new RegisterRequest();

        request.setEmail("customer@gmail.com");
        request.setPassword("Password@123");

        when(userRepository.existsByEmail("customer@gmail.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password@123"))
                .thenReturn("hashed-password");

        User savedUser = new User();

        savedUser.setId(1L);
        savedUser.setEmail("customer@gmail.com");
        savedUser.setPasswordHash("hashed-password");
        savedUser.setRole(Role.CUSTOMER);
        savedUser.setCustomerId(25L);
        savedUser.setEnabled(true);

        when(userRepository.save(any(User.class)))
                .thenReturn(savedUser);

        authService.register(request);

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository)
                .save(userCaptor.capture());

        User capturedUser = userCaptor.getValue();

        assertEquals(
                Role.CUSTOMER,
                capturedUser.getRole()
        );
    }


    @Test
    void registerHashesPasswordBeforeSaving() {

        RegisterRequest request = new RegisterRequest();

        request.setEmail("customer@gmail.com");
        request.setPassword("Password@123");

        when(userRepository.existsByEmail("customer@gmail.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password@123"))
                .thenReturn("hashed-password");

        User savedUser = new User();

        savedUser.setId(1L);
        savedUser.setEmail("customer@gmail.com");
        savedUser.setPasswordHash("hashed-password");
        savedUser.setRole(Role.CUSTOMER);
        savedUser.setCustomerId(25L);
        savedUser.setEnabled(true);

        when(userRepository.save(any(User.class)))
                .thenReturn(savedUser);

        authService.register(request);

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository)
                .save(userCaptor.capture());

        User capturedUser = userCaptor.getValue();

        assertEquals(
                "hashed-password",
                capturedUser.getPasswordHash()
        );

        assertNotEquals(
                "Password@123",
                capturedUser.getPasswordHash()
        );
    }
    
    @Test
    void loginSuccessfully() {

        LoginRequest request = new LoginRequest();

        request.setEmail("Customer@Gmail.com");
        request.setPassword("Password@123");

        User user = new User();

        user.setId(1L);
        user.setEmail("customer@gmail.com");
        user.setPasswordHash("hashed-password");
        user.setRole(Role.CUSTOMER);
        user.setEnabled(true);
        
        RefreshTokenService.IssuedRefreshToken issuedRefreshToken =
                new RefreshTokenService.IssuedRefreshToken(
                        "test-refresh-token",
                        UUID.randomUUID(),
                        LocalDateTime.now().plusDays(7),
                        user.getId()
                );
        

        when(userRepository.findByEmail("customer@gmail.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                "Password@123",
                "hashed-password"
        )).thenReturn(true);

        when(jwtService.generateToken(user))
                .thenReturn("jwt-token");
        
        when(refreshTokenService.createToken(user))
        .thenReturn(issuedRefreshToken);

        AuthResult response =
                authService.login(request);

        assertNotNull(response);

        assertEquals(
                "jwt-token",
                response.loginResponse().getAccessToken()
        );

        assertEquals(
                "Bearer",
                response.loginResponse().getTokenType()
        );

        assertEquals(
                1L,
                response.loginResponse().getUserId()
        );

        assertEquals(
                "customer@gmail.com",
                response.loginResponse().getEmail()
        );

        assertEquals(
                Role.CUSTOMER,
                response.loginResponse().getRole()
        );
        
        assertEquals("test-refresh-token", response.refreshToken());

        verify(userRepository)
                .findByEmail("customer@gmail.com");

        verify(passwordEncoder)
                .matches(
                        "Password@123",
                        "hashed-password"
                );
        
        verify(refreshTokenService).createToken(user);

        verify(jwtService)
                .generateToken(user);
    }
    
    @Test
    void loginThrowsExceptionWhenUserDoesNotExist() {

        LoginRequest request = new LoginRequest();

        request.setEmail("unknown@gmail.com");
        request.setPassword("Password@123");

        when(userRepository.findByEmail("unknown@gmail.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(request)
        );

        verify(passwordEncoder, never())
                .matches(anyString(), anyString());

        verify(jwtService, never())
                .generateToken(any(User.class));
    }
    
    @Test
    void loginThrowsExceptionWhenPasswordIsIncorrect() {

        LoginRequest request = new LoginRequest();

        request.setEmail("customer@gmail.com");
        request.setPassword("WrongPassword");

        User user = new User();

        user.setId(1L);
        user.setEmail("customer@gmail.com");
        user.setPasswordHash("hashed-password");
        user.setRole(Role.CUSTOMER);
        user.setEnabled(true);

        when(userRepository.findByEmail("customer@gmail.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                "WrongPassword",
                "hashed-password"
        )).thenReturn(false);

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(request)
        );

        verify(jwtService, never())
                .generateToken(any(User.class));
    }
    
    @Test
    void loginThrowsExceptionWhenUserIsDisabled() {

        LoginRequest request = new LoginRequest();

        request.setEmail("customer@gmail.com");
        request.setPassword("Password@123");

        User user = new User();

        user.setId(1L);
        user.setEmail("customer@gmail.com");
        user.setPasswordHash("hashed-password");
        user.setRole(Role.CUSTOMER);
        user.setEnabled(false);

        when(userRepository.findByEmail("customer@gmail.com"))
                .thenReturn(Optional.of(user));

        assertThrows(
                UserDisabledException.class,
                () -> authService.login(request)
        );

        verify(passwordEncoder, never())
                .matches(anyString(), anyString());

        verify(jwtService, never())
                .generateToken(any(User.class));
    }
    
    @Test
    void loginNormalizesEmail() {

        LoginRequest request = new LoginRequest();

        request.setEmail("  CUSTOMER@GMAIL.COM  ");
        request.setPassword("Password@123");

        User user = new User();

        user.setId(1L);
        user.setEmail("customer@gmail.com");
        user.setPasswordHash("hashed-password");
        user.setRole(Role.CUSTOMER);
        user.setEnabled(true);

        RefreshTokenService.IssuedRefreshToken issuedRefreshToken =
                new RefreshTokenService.IssuedRefreshToken(
                        "test-refresh-token",
                        UUID.randomUUID(),
                        LocalDateTime.now().plusDays(7),
                        user.getId()
                );
        
        when(userRepository.findByEmail("customer@gmail.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                "Password@123",
                "hashed-password"
        )).thenReturn(true);

        when(jwtService.generateToken(user))
                .thenReturn("jwt-token");
        
        when(refreshTokenService.createToken(user))
        .thenReturn(issuedRefreshToken);

        AuthResult response =
                authService.login(request);

        assertEquals(
                "customer@gmail.com",
                response.loginResponse().getEmail()
        );

        verify(userRepository)
                .findByEmail("customer@gmail.com");
    }
    
    @Test
    void adminCanRefreshTokenWithoutCustomerId() {

        String existingToken = "existing-admin-token";

        User admin = new User();
        admin.setId(10L);
        admin.setEmail("admin@icms.example");
        admin.setRole(Role.ADMIN);
        admin.setEnabled(true);
        admin.setCustomerId(null);


        when(userRepository.findById(10L))
                .thenReturn(Optional.of(admin));

        when(jwtService.generateToken(admin))
                .thenReturn("refreshed-admin-token");

        when(refreshTokenService.validateAndGetContext(existingToken))
        .thenReturn(createTokenContext(10L));
        
        when(refreshTokenService.rotateToken(existingToken))
        .thenReturn(new RefreshTokenService.IssuedRefreshToken(
                "new-admin-token",
                UUID.randomUUID(),
                LocalDateTime.now().plusDays(7),
                10L
        ));
        
        AuthResult response =
                authService.refresh(existingToken);

        assertNotNull(response);
        assertEquals(
                "refreshed-admin-token",
                response.loginResponse().getAccessToken()
        );
        assertEquals(Role.ADMIN, response.loginResponse().getRole());

        verify(jwtService).generateToken(admin);
    }
    
    @Test
    void claimsOfficerCanRefreshTokenWithoutCustomerId() {

        String existingToken = "existing-officer-token";

        User officer = new User();
        officer.setId(20L);
        officer.setEmail("officer@icms.example");
        officer.setRole(Role.CLAIMS_OFFICER);
        officer.setEnabled(true);
        officer.setCustomerId(null);

        when(userRepository.findById(20L))
                .thenReturn(Optional.of(officer));

        when(jwtService.generateToken(officer))
                .thenReturn("refreshed-officer-token");

        when(refreshTokenService.validateAndGetContext(existingToken))
        .thenReturn(createTokenContext(20L));

        when(refreshTokenService.rotateToken(existingToken))
        .thenReturn(new RefreshTokenService.IssuedRefreshToken(
                "new-officer-token",
                UUID.randomUUID(),
                LocalDateTime.now().plusDays(7),
                20L
        ));
        
        AuthResult response =
                authService.refresh(existingToken);

        assertNotNull(response);
        assertEquals(
                "refreshed-officer-token",
                response.loginResponse().getAccessToken()
        );
        assertEquals(Role.CLAIMS_OFFICER, response.loginResponse().getRole());

        verify(jwtService).generateToken(officer);
    }
    
    @Test
    void customerWithoutCustomerIdCannotRefreshToken() {

        String existingToken = "existing-customer-token";

        User customer = new User();
        customer.setId(30L);
        customer.setEmail("customer@icms.example");
        customer.setRole(Role.CUSTOMER);
        customer.setEnabled(true);
        customer.setCustomerId(null);


        when(userRepository.findById(30L))
                .thenReturn(Optional.of(customer));
        
        when(refreshTokenService.validateAndGetContext(existingToken))
        .thenReturn(createTokenContext(30L));

        assertThrows(
                CustomerLinkPendingException.class,
                () -> authService.refresh(existingToken)
        );

        verify(jwtService, never()).generateToken(any(User.class));
        
        verify(refreshTokenService, never()).rotateToken(existingToken);
    }
    
    @Test
    void refreshTokenRejectsInvalidToken() {

        String invalidToken = "invalid-token";

        when(refreshTokenService.validateAndGetContext(invalidToken))
        .thenThrow(new InvalidRefreshTokenException());

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> authService.refresh(invalidToken)
        );

        verify(userRepository, never()).findById(anyLong());

        verify(jwtService, never())
                .generateToken(any(User.class));
    }

    @Test
    void refreshTokenRejectsWhenUserDoesNotExist() {

        String existingToken = "valid-token";

        when(refreshTokenService.validateAndGetContext(existingToken))
        .thenReturn(createTokenContext(99L));
        
        when(userRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.refresh(existingToken)
        );

        verify(userRepository).findById(99L);

        verify(jwtService, never())
                .generateToken(any(User.class));
    }

    @Test
    void refreshTokenRejectsDisabledUser() {

        String existingToken = "valid-token";

        User disabledUser = new User();
        disabledUser.setId(40L);
        disabledUser.setEmail("disabled@icms.example");
        disabledUser.setRole(Role.ADMIN);
        disabledUser.setEnabled(false);

        when(refreshTokenService.validateAndGetContext(existingToken))
        .thenReturn(createTokenContext(40L));

        when(userRepository.findById(40L))
                .thenReturn(Optional.of(disabledUser));

        assertThrows(
                UserDisabledException.class,
                () -> authService.refresh(existingToken)
        );

        verify(userRepository).findById(40L);

        verify(jwtService, never())
                .generateToken(any(User.class));
        
        verify(refreshTokenService).revokeSession(any(UUID.class));

        verify(refreshTokenService, never())
                .rotateToken(existingToken);

        verify(jwtService, never())
                .generateToken(any(User.class));
    }
    
    private RefreshTokenService.RefreshTokenContext createTokenContext(
            Long userId
    ) {
        return new RefreshTokenService.RefreshTokenContext(
                userId,
                UUID.randomUUID()
        );
    }
}
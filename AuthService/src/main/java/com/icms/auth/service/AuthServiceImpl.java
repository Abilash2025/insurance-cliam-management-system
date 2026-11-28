package com.icms.auth.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.icms.auth.dto.AuthResult;
import com.icms.auth.dto.CreateUserRequest;
import com.icms.auth.dto.CreateUserResponse;
import com.icms.auth.dto.LoginRequest;
import com.icms.auth.dto.LoginResponse;
import com.icms.auth.dto.RegisterRequest;
import com.icms.auth.dto.RegisterResponse;
import com.icms.auth.entity.Role;
import com.icms.auth.entity.User;
import com.icms.auth.exception.CustomerLinkPendingException;
import com.icms.auth.exception.EmailAlreadyExistsException;
import com.icms.auth.exception.InvalidCredentialsException;
import com.icms.auth.exception.RefreshTokenReuseException;
import com.icms.auth.exception.UserDisabledException;
import com.icms.auth.repository.UserRepository;
import com.icms.auth.security.JwtService;

@Service
public class AuthServiceImpl implements AuthService{

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final RefreshTokenService refreshTokenService;

	
	public AuthServiceImpl(UserRepository userRepository, 
			PasswordEncoder passwordEncoder, 
			JwtService jwtService,
			RefreshTokenService refreshTokenService) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.refreshTokenService = refreshTokenService;
		
	}
	
	@Transactional
	public RegisterResponse register(RegisterRequest request) {
		String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException(email);
        }

        User user = new User();

        user.setEmail(email);
        user.setPasswordHash(
                passwordEncoder.encode(request.getPassword())
        );
        user.setRole(Role.CUSTOMER);
        user.setEnabled(true);

        User savedUser = userRepository.save(user);

        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getEmail(),
                savedUser.getRole(),
                savedUser.isEnabled()
        );
	}
	
	@Transactional
	public AuthResult login(LoginRequest request) {

	    String email = request.getEmail()
	            .trim()
	            .toLowerCase();

	    User user = userRepository.findByEmail(email)
	            .orElseThrow(InvalidCredentialsException::new);

	    if (!user.isEnabled()) {
	        throw new UserDisabledException();
	    }

	    if (!passwordEncoder.matches(
	            request.getPassword(),
	            user.getPasswordHash()
	    )) {
	        throw new InvalidCredentialsException();
	    }

	    String token = jwtService.generateToken(user);

	    RefreshTokenService.IssuedRefreshToken issuedRefreshToken =
	            refreshTokenService.createToken(user);
	    
	    LoginResponse loginResponse = new  LoginResponse(
	            token,
	            "Bearer",
	            user.getId(),
	            user.getEmail(),
	            user.getRole()
	    );
	    
	    return new AuthResult(loginResponse, 
	    		issuedRefreshToken.rawToken(),
	    		issuedRefreshToken.expiresAt());
	}
	
	@Transactional(
		    noRollbackFor = {
		        RefreshTokenReuseException.class,
		        UserDisabledException.class
		    }
		)
		@Override
		public AuthResult refresh(String refreshToken) {

		    // 1. Validate the existing refresh token and acquire its row lock.
		    RefreshTokenService.RefreshTokenContext tokenContext =
		            refreshTokenService.validateAndGetContext(refreshToken);

		    // 2. Retrieve the latest user record.
		    User user = userRepository.findById(tokenContext.userId())
		            .orElseThrow(InvalidCredentialsException::new);

		    // 3. Revoke the entire session if the account is disabled.
		    if (!user.isEnabled()) {

		        refreshTokenService.revokeSession(
		                tokenContext.tokenFamilyId()
		        );

		        // The transaction must commit the family revocation.
		        throw new UserDisabledException();
		    }

		    // 4. Ensure customer profile linking is complete.
		    if (user.getRole() == Role.CUSTOMER
		            && user.getCustomerId() == null) {

		        throw new CustomerLinkPendingException();
		    }

		    // 5. Rotate the refresh token only after all checks succeed.
		    RefreshTokenService.IssuedRefreshToken issuedToken =
		            refreshTokenService.rotateToken(refreshToken);

		    // 6. Generate an access token using the latest user details.
		    String accessToken = jwtService.generateToken(user);

		    LoginResponse loginResponse = new LoginResponse(
		            accessToken,
		            "Bearer",
		            user.getId(),
		            user.getEmail(),
		            user.getRole()
		    );

		    // 7. Return both newly issued credentials.
		    return new AuthResult(
		            loginResponse,
		            issuedToken.rawToken(),
		            issuedToken.expiresAt()
		    );
		}
	
	@Transactional
	@Override
	public void logout(String refreshToken) {
	    refreshTokenService.revokeSessionByToken(refreshToken);
	}
	
	@Transactional
	@Override
	public CreateUserResponse createUser(CreateUserRequest request) {

	    String email = request.getEmail()
	            .trim()
	            .toLowerCase();

	    if (userRepository.existsByEmail(email)) {
	        throw new EmailAlreadyExistsException(email);
	    }

	    User user = new User();

	    user.setEmail(email);

	    user.setPasswordHash(
	            passwordEncoder.encode(request.getPassword())
	    );

	    user.setRole(request.getRole());

	    user.setEnabled(true);

	    // Customer profiles are maintained by Customer Service.
	    // CustomerCreatedEvent will link the account by email.
	    user.setCustomerId(null);

	    User savedUser = userRepository.save(user);

	    return new CreateUserResponse(
	            savedUser.getId(),
	            savedUser.getCustomerId(),
	            savedUser.getEmail(),
	            savedUser.getRole(),
	            savedUser.isEnabled()
	    );
	}
}

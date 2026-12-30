package com.example.authentication_api.service;

import com.example.authentication_api.exception.RefreshTokenExpiredException;
import com.example.authentication_api.exception.RefreshTokenNotFoundException;
import com.example.authentication_api.exception.RefreshTokenReuseException;
import com.example.authentication_api.exception.UserAlreadyExistsException;
import com.example.authentication_api.model.dto.LoginDTO;
import com.example.authentication_api.model.dto.RegisterDTO;
import com.example.authentication_api.model.entity.RefreshToken;
import com.example.authentication_api.model.entity.User;
import com.example.authentication_api.model.mapper.UserMapper;
import com.example.authentication_api.repository.RefreshTokenRepository;
import com.example.authentication_api.repository.UserRepository;
import com.example.authentication_api.security.RefreshTokenService;
import com.example.authentication_api.security.TokenPair;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@RequiredArgsConstructor
@Log4j2
@Service
public class AuthService {
    private final UserRepository userRepository;

    private final RefreshTokenRepository refreshTokenRepository;

    private final BCryptPasswordEncoder passwordEncoder;

    private final RefreshTokenService refreshTokenService;

    private final AuthenticationManager authenticationManager;

    public void register(RegisterDTO dto) {
        User user = UserMapper.INSTANCE.toUser(dto);

        if (Objects.nonNull(userRepository.findByEmail(user.getEmail()))) {
            throw new UserAlreadyExistsException("Nao e possivel registrar um usuario ja existente");
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        log.info("salvando usuario no db");
        userRepository.save(user);
    }

    @Transactional
    public TokenPair login(LoginDTO dto) {
        UsernamePasswordAuthenticationToken usernamePassword = new UsernamePasswordAuthenticationToken(dto.email(), dto.password());
        Authentication authentication = authenticationManager.authenticate(usernamePassword);

        TokenPair tokenPair = refreshTokenService.generateTokenPair((User) Objects.requireNonNull(authentication.getPrincipal()));

        refreshTokenRepository.save(tokenPair.refreshToken());

        return tokenPair;
    }

    public List<User> findAll() {
        return userRepository.findAll();
    }

    @Transactional(noRollbackFor = RefreshTokenReuseException.class)
    public TokenPair refresh(String rawRefreshToken) {
        String hashToken = refreshTokenService.hashToken(rawRefreshToken);

        RefreshToken refreshTokenOld = refreshTokenRepository.findByTokenHash(hashToken).orElseThrow(RefreshTokenNotFoundException::new);
        User user = refreshTokenOld.getUser();

        if (refreshTokenOld.isRevoked()) {
            revokeUserTokens(user);
            throw new RefreshTokenReuseException();
        }
        if (refreshTokenOld.isExpired())
            throw new RefreshTokenExpiredException("Refresh Token expirado em " + refreshTokenOld.getExpiresAt());

        TokenPair tokenPair = refreshTokenService.generateTokenPair(user);
        refreshTokenOld.revoke();
        refreshTokenRepository.saveAll(List.of(refreshTokenOld, tokenPair.refreshToken()));

        return tokenPair;
    }

    private void revokeUserTokens(User user) {
        List<RefreshToken> userTokens = refreshTokenRepository.findByUser(user);
        userTokens.forEach(RefreshToken::revoke);
        refreshTokenRepository.saveAll(userTokens);
    }

    public void logout(String rawRefreshToken) {
        String hashToken = refreshTokenService.hashToken(rawRefreshToken);
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(hashToken).orElseThrow(RefreshTokenNotFoundException::new);

        refreshToken.revoke();
        refreshTokenRepository.save(refreshToken);
    }
}

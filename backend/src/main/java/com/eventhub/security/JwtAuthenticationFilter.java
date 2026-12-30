package com.eventhub.security;

import com.eventhub.common.security.EventHubPrincipal;
import com.eventhub.user.entity.User;
import com.eventhub.user.repo.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Chữ ký JWT hợp lệ là chưa đủ: mỗi request đối chiếu lại tài khoản trong DB để khóa tài khoản
 * và đổi mật khẩu có hiệu lực ngay, vai trò cũng lấy từ DB.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            authenticate(request, header.substring(7));
        }
        filterChain.doFilter(request, response);
    }

    private void authenticate(HttpServletRequest request, String token) {
        try {
            Claims claims = jwtService.parseClaims(token);
            User user = userRepository.findById(Long.valueOf(claims.getSubject())).orElse(null);
            if (user == null || !Boolean.TRUE.equals(user.getIsActive())
                    || !jwtService.matchesCurrentCredential(claims, user)) {
                return;
            }
            EventHubPrincipal principal = new EventHubPrincipal(
                    user.getId(), user.getEmail(), "", user.getRole(), true);
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
        }
    }
}

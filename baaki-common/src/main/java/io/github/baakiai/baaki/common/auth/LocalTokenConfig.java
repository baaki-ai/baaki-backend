package io.github.baakiai.baaki.common.auth;

import com.nimbusds.jwt.PlainJWT;
import java.text.ParseException;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.MappedJwtClaimSetConverter;

/** Accepts the Firebase emulator's unsigned tokens. Laptop only: anyone can write an unsigned token. */
@Configuration
@Profile("local")
public class LocalTokenConfig {

    @Bean
    JwtDecoder localTokenDecoder(
        @Value("${baaki.firebase.project-id}") String projectId,
        @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuer) {
        if (!projectId.startsWith("demo-")) {
            throw new IllegalStateException("The local profile only works with a demo- Firebase project");
        }
        OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
            JwtValidators.createDefaultWithIssuer(issuer),
            new JwtClaimValidator<List<String>>("aud", aud -> aud != null && aud.contains(projectId)));
        MappedJwtClaimSetConverter claims = MappedJwtClaimSetConverter.withDefaults(Map.of());

        return token -> {
            Jwt jwt = read(token, claims);
            var result = validator.validate(jwt);
            if (result.hasErrors()) {
                throw new JwtValidationException("Invalid token", result.getErrors());
            }
            return jwt;
        };
    }

    private static Jwt read(String token, MappedJwtClaimSetConverter claims) {
        try {
            PlainJWT parsed = PlainJWT.parse(token);
            Map<String, Object> values = claims.convert(parsed.getJWTClaimsSet().getClaims());
            return Jwt.withTokenValue(token)
                .headers(headers -> headers.putAll(parsed.getHeader().toJSONObject()))
                .claims(all -> all.putAll(values))
                .build();
        } catch (ParseException | IllegalArgumentException e) {
            throw new BadJwtException("Not an emulator token", e);
        }
    }
}

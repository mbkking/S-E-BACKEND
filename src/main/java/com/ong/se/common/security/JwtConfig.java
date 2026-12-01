package com.ong.se.common.security;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;

/**
 * Beans JWT RS256 (B-06). La clé publique et l'issuer/audience sont validés à
 * chaque requête protégée. Le {@code kid} est émis dans l'en-tête pour
 * documenter la rotation.
 */
@Configuration
public class JwtConfig {

	@Bean
	public JwtKeyPair jwtKeyPair(JwtProperties properties, Environment environment) {
		boolean production = environment.acceptsProfiles(Profiles.of("prod"));
		return JwtKeyLoader.load(properties, !production);
	}

	@Bean
	public JwtEncoder jwtEncoder(JwtKeyPair keyPair) {
		RSAKey rsaKey = new RSAKey.Builder(keyPair.publicKey())
				.privateKey(keyPair.privateKey())
				.keyID(keyPair.keyId())
				.build();
		return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(rsaKey)));
	}

	@Bean
	public JwtDecoder jwtDecoder(JwtKeyPair keyPair, JwtProperties properties) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(keyPair.publicKey()).build();
		OAuth2TokenValidator<Jwt> timestamps = new JwtTimestampValidator(properties.getClockSkew());
		OAuth2TokenValidator<Jwt> issuer = new JwtIssuerValidator(properties.getIssuer());
		OAuth2TokenValidator<Jwt> audience = new JwtClaimValidator<List<String>>(
				JwtClaimNames.AUD,
				audienceClaim -> audienceClaim != null && audienceClaim.contains(properties.getAudience()));
		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(timestamps, issuer, audience));
		return decoder;
	}
}

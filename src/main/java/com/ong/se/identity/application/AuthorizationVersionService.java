// Classe Java AuthorizationVersionService du backend S&E.
package com.ong.se.identity.application;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.common.security.PermissionEvaluator;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.UserRepository;

@Service
public class AuthorizationVersionService {

	private final UserRepository userRepository;

	private final PermissionEvaluator permissionEvaluator;

	public AuthorizationVersionService(UserRepository userRepository, PermissionEvaluator permissionEvaluator) {
		this.userRepository = userRepository;
		this.permissionEvaluator = permissionEvaluator;
	}

	@Transactional
	public void bump(UUID userId) {
		User user = userRepository.findById(userId).orElse(null);
		if (user == null) {
			return;
		}
		user.setAuthzVersion(user.getAuthzVersion() + 1);
		userRepository.save(user);
		permissionEvaluator.invalidate(userId);
	}
}

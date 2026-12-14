// Recherche des destinataires d'une notification, par permission et perimetre.
package com.ong.se.notification.application;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Les destinataires sont choisis par permission, jamais par nom de role : la regle reste
 * juste quand une organisation cree ses propres roles. Le perimetre suit celui des
 * affectations : affectation sans projet (toute l'organisation) ou sur le projet vise.
 */
@Component
public class NotificationRecipients {

	private final NamedParameterJdbcTemplate jdbc;

	public NotificationRecipients(JdbcTemplate jdbcTemplate) {
		this.jdbc = new NamedParameterJdbcTemplate(jdbcTemplate);
	}

	/** Utilisateurs actifs ayant la permission sur ce projet (ou sur toute l'organisation). */
	public Set<UUID> withPermission(UUID organizationId, String permission, UUID projectId) {
		List<UUID> ids = jdbc.queryForList("""
				select distinct a.user_id
				from user_role_assignments a
				join users u on u.id = a.user_id and u.active
				join role_permissions rp on rp.role_id = a.role_id
				join permissions p on p.id = rp.permission_id
				where a.organization_id = :org
				  and p.code = :permission
				  and (a.project_id is null or a.project_id = :project)
				""", params(organizationId, projectId).addValue("permission", permission), UUID.class);
		return new LinkedHashSet<>(ids);
	}

	/**
	 * Permissions et roles de chaque utilisateur actif couvrant le projet : sert a rejouer
	 * les regles d'un circuit (qui a une action a faire maintenant).
	 */
	public Map<UUID, Grants> grantsOnProject(UUID organizationId, UUID projectId) {
		Map<UUID, Grants> grants = new HashMap<>();
		jdbc.query("""
				select a.user_id, r.code as role_code, p.code as permission
				from user_role_assignments a
				join users u on u.id = a.user_id and u.active
				join roles r on r.id = a.role_id
				left join role_permissions rp on rp.role_id = r.id
				left join permissions p on p.id = rp.permission_id
				where a.organization_id = :org
				  and (a.project_id is null or a.project_id = :project)
				""", params(organizationId, projectId), row -> {
			Grants entry = grants.computeIfAbsent(row.getObject("user_id", UUID.class), id -> new Grants());
			entry.roles().add(row.getString("role_code"));
			String permission = row.getString("permission");
			if (permission != null) {
				entry.permissions().add(permission);
			}
		});
		return grants;
	}

	private static MapSqlParameterSource params(UUID organizationId, UUID projectId) {
		return new MapSqlParameterSource()
				.addValue("org", organizationId)
				.addValue("project", projectId);
	}

	/** Roles et permissions d'un utilisateur dans le perimetre. */
	public record Grants(Set<String> roles, Set<String> permissions) {

		public Grants() {
			this(new HashSet<>(), new HashSet<>());
		}
	}
}

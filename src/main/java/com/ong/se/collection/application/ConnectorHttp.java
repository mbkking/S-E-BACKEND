// Appels HTTP sortants des connecteurs de collecte, avec garde-fous (B43).
package com.ong.se.collection.application;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.ValidationException;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Le serveur appelle une adresse saisie par un utilisateur : sans precaution, un connecteur
 * pourrait viser le reseau interne (SSRF). Regles :
 * <ul>
 * <li>HTTPS obligatoire, sauf {@code app.connectors.allow-http=true} (developpement) ;</li>
 * <li>adresse publique obligatoire (pas de boucle locale, reseau prive, lien local),
 * sauf {@code app.connectors.allow-private-hosts=true} pour un serveur ODK Central
 * heberge sur le reseau de l'organisation ;</li>
 * <li>les liens de pagination restent sur l'hote du connecteur ;</li>
 * <li>delais courts et reponse plafonnee.</li>
 * </ul>
 */
@Component
public class ConnectorHttp {

	private static final Duration TIMEOUT = Duration.ofSeconds(30);
	private static final long MAX_BYTES = 30L * 1024 * 1024;

	private final HttpClient client = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(10))
			.followRedirects(HttpClient.Redirect.NEVER)
			.build();
	private final ObjectMapper objectMapper;
	private final boolean allowHttp;
	private final boolean allowPrivateHosts;

	public ConnectorHttp(ObjectMapper objectMapper,
			@Value("${app.connectors.allow-http:false}") boolean allowHttp,
			@Value("${app.connectors.allow-private-hosts:false}") boolean allowPrivateHosts) {
		this.objectMapper = objectMapper;
		this.allowHttp = allowHttp;
		this.allowPrivateHosts = allowPrivateHosts;
	}

	/** Adresse de serveur normalisee (sans barre finale) ; refusee si elle ne respecte pas les regles. */
	public String requireAllowedBase(String serverUrl) {
		if (serverUrl == null || serverUrl.isBlank()) throw new ValidationException("serverUrl", "requis");
		String trimmed = serverUrl.trim().replaceAll("/+$", "");
		URI uri = parse(trimmed);
		requireAllowed(uri);
		return trimmed;
	}

	/** GET JSON ; {@code base} sert a verifier que l'URL reste sur l'hote du connecteur. */
	public JsonNode getJson(String base, String url, String authorization) {
		URI uri = parse(url);
		URI baseUri = parse(base);
		if (!uri.getHost().equalsIgnoreCase(baseUri.getHost())) {
			throw new ApiException(ErrorCode.BAD_REQUEST, "Lien de pagination hors du serveur source.");
		}
		requireAllowed(uri);

		HttpRequest request = HttpRequest.newBuilder(uri)
				.timeout(TIMEOUT)
				.header("Accept", "application/json")
				.header("Authorization", authorization)
				.GET()
				.build();
		try {
			HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
			try (InputStream body = response.body()) {
				int status = response.statusCode();
				if (status == 401 || status == 403) {
					throw new ApiException(ErrorCode.BAD_REQUEST, "Identifiants refusés par le serveur source.");
				}
				if (status == 404) {
					throw new ApiException(ErrorCode.BAD_REQUEST, "Formulaire introuvable sur le serveur source.");
				}
				if (status < 200 || status >= 300) {
					throw new ApiException(ErrorCode.BAD_REQUEST, "Le serveur source a répondu " + status + ".");
				}
				byte[] bytes = body.readNBytes((int) MAX_BYTES + 1);
				if (bytes.length > MAX_BYTES) {
					throw new ApiException(ErrorCode.BAD_REQUEST, "Réponse du serveur source trop volumineuse.");
				}
				return objectMapper.readTree(bytes);
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new ApiException(ErrorCode.BAD_REQUEST, "Appel au serveur source interrompu.");
		} catch (IOException e) {
			throw new ApiException(ErrorCode.BAD_REQUEST, "Serveur source injoignable.");
		}
	}

	/** IPv6 prive (fc00::/7), non couvert par isSiteLocalAddress. */
	private static boolean isUniqueLocalIpv6(InetAddress address) {
		return address instanceof java.net.Inet6Address && (address.getAddress()[0] & 0xfe) == 0xfc;
	}

	private static URI parse(String url) {
		try {
			URI uri = URI.create(url);
			if (uri.getHost() == null || uri.getScheme() == null) throw new IllegalArgumentException();
			return uri;
		} catch (IllegalArgumentException e) {
			throw new ValidationException("serverUrl", "adresse invalide");
		}
	}

	private void requireAllowed(URI uri) {
		String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
		boolean secure = "https".equals(scheme);
		if (!secure && !(allowHttp && "http".equals(scheme))) {
			throw new ValidationException("serverUrl", "HTTPS obligatoire");
		}
		if (allowPrivateHosts) return;

		try {
			for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
				if (address.isLoopbackAddress() || address.isSiteLocalAddress() || address.isLinkLocalAddress()
						|| address.isAnyLocalAddress() || address.isMulticastAddress() || isUniqueLocalIpv6(address)) {
					throw new ValidationException("serverUrl", "adresse réseau interne refusée");
				}
			}
		} catch (UnknownHostException e) {
			throw new ValidationException("serverUrl", "serveur inconnu");
		}
	}
}

// Repository JPA DocumentDownloadToken du module M10.
package com.ong.se.document.infrastructure;
import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.document.domain.DocumentDownloadToken;
public interface DocumentDownloadTokenRepository extends JpaRepository<DocumentDownloadToken, UUID> { Optional<DocumentDownloadToken> findByToken(String token); }

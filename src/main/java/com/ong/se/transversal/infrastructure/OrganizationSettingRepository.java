// Repository JPA OrganizationSetting du module M11.
package com.ong.se.transversal.infrastructure;
import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.transversal.domain.OrganizationSetting;
public interface OrganizationSettingRepository extends JpaRepository<OrganizationSetting, UUID> {
    Optional<OrganizationSetting> findBySettingKey(String settingKey);
    List<OrganizationSetting> findAllByOrderBySettingKeyAsc();
}

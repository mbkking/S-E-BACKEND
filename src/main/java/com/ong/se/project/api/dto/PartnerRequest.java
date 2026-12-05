// DTO PartnerRequest du module M1 Projets et programmes.
package com.ong.se.project.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PartnerRequest(
		@NotBlank @Size(max = 200) String name,
		@Size(max = 50) String code,
		@Size(max = 40) String type,
		@Size(max = 200) String contactName,
		@Email @Size(max = 200) String contactEmail,
		@Size(max = 50) String contactPhone,
		@Size(max = 2000) String address,
		@Size(max = 100) String country,
		@Size(max = 320) String website,
		@Size(max = 5000) String notes,
		Boolean active
) {
}

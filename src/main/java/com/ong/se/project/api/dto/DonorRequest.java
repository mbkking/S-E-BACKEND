// DTO de creation/modification d'un bailleur.
package com.ong.se.project.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DonorRequest(
		@NotBlank @Size(max = 50) String code,
		@NotBlank @Size(max = 200) String name,
		@Size(max = 40) String type,
		@Size(max = 100) String country,
		@Size(max = 2000) String address,
		@Size(max = 200) String contactName,
		@Email @Size(max = 320) String contactEmail,
		@Size(max = 50) String contactPhone,
		@Size(max = 320) String website,
		@Size(max = 5000) String institutionalInfo,
		Boolean active
) {
}

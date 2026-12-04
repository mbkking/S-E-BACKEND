// Classe Java LoginRequest du backend S&E.
package com.ong.se.identity.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(

		@NotBlank @Email @Size(max = 320) String email,

		@NotBlank @Size(max = 200) String password,

		DeviceInfo deviceInfo,

		@Size(max = 10) String mfaCode) {

	public record DeviceInfo(@Size(max = 100) String deviceId, @Size(max = 100) String label) {
	}
}

package com.postuli.backend.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Corps de POST /api/v1/devices : le jeton FCM du téléphone de l'étudiante connectée. */
public record DeviceRequestDto(
		@NotBlank(message = "est obligatoire") @Size(max = 512, message = "512 caractères maximum") String token) {
}

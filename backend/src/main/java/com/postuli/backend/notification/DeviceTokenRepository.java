package com.postuli.backend.notification;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux jetons des téléphones. */
public interface DeviceTokenRepository extends JpaRepository<DeviceToken, Long> {
}

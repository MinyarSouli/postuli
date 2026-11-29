package com.postuli.backend.notification;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux jetons des téléphones. */
public interface DeviceTokenRepository extends JpaRepository<DeviceToken, Long> {

	Optional<DeviceToken> findByToken(String token);

	/** Les jetons des téléphones de ces étudiantes (une étudiante peut en avoir plusieurs). */
	List<DeviceToken> findByEtudiantIdIn(Collection<Long> etudiantIds);
}

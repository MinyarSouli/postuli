package com.postuli.backend.notification;

import java.time.Instant;

import com.postuli.backend.etudiant.Etudiant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

/** Jeton FCM d'un téléphone, pour lui envoyer des notifications push (phase 16). */
@Entity
@Table(name = "device_token")
@Getter
@Setter
@NoArgsConstructor
public class DeviceToken {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** Une étudiante peut avoir plusieurs téléphones. */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "etudiant_id", nullable = false)
	private Etudiant etudiant;

	@Column(nullable = false, unique = true, length = 512)
	private String token;

	@UpdateTimestamp
	@Column(name = "updated_at")
	private Instant updatedAt;
}

package com.postuli.backend.autofill;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux correspondances de champs. */
public interface FieldMappingRepository extends JpaRepository<FieldMapping, Long> {

	/** Les correspondances d'un site, dans l'ordre où elles ont été enregistrées. */
	List<FieldMapping> findBySiteIdOrderByIdAsc(Long siteId);
}

package com.postuli.backend.autofill;

import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux correspondances de champs. */
public interface FieldMappingRepository extends JpaRepository<FieldMapping, Long> {
}

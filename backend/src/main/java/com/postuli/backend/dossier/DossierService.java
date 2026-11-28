package com.postuli.backend.dossier;

import java.util.Optional;

import com.postuli.backend.dossier.dto.DossierDto;
import com.postuli.backend.dossier.dto.DossierRequestDto;
import com.postuli.backend.dossier.mapper.DossierMapper;
import com.postuli.backend.etudiant.EtudiantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lecture et enregistrement du dossier unique de l'étudiante connectée (BF3, BF4, BF6, BF7).
 * Le dossier est créé au premier enregistrement (ou au premier document) ; avant, GET renvoie un dossier vide.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DossierService {

	private final DossierRepository dossierRepository;
	private final EtudiantRepository etudiantRepository;
	private final DossierMapper dossierMapper;
	private final CompletudeService completudeService;

	/** Dossier de l'étudiante ; s'il n'existe pas encore, un dossier vide (id null, version 0), sans rien écrire en base. */
	public DossierDto getDossier(Long etudiantId) {
		return trouverDossier(etudiantId).orElseGet(() -> toDto(new Dossier()));
	}

	/** Dossier déjà enregistré en base (vide si l'étudiante n'a encore rien enregistré) ; sert au snapshot des candidatures. */
	public Optional<DossierDto> trouverDossier(Long etudiantId) {
		return dossierRepository.findByEtudiantId(etudiantId).map(this::toDto);
	}

	/**
	 * Remplace le contenu du dossier par la requête et augmente la version de 1.
	 * Pas de contrôle de version : en cas de conflit, la version de l'étudiante gagne (section 4.4).
	 */
	@Transactional
	public DossierDto enregistrer(Long etudiantId, DossierRequestDto requete) {
		Dossier dossier = trouverOuCreer(etudiantId);
		dossierMapper.appliquer(requete, dossier);
		dossier.setVersion(dossier.getVersion() + 1);
		// saveAndFlush : l'UPDATE est envoyé tout de suite, donc updatedAt est rempli dans la réponse
		return toDto(dossierRepository.saveAndFlush(dossier));
	}

	/** Dossier existant, ou nouveau dossier vide enregistré pour l'étudiante (utilisé aussi par DocumentService). */
	@Transactional
	public Dossier trouverOuCreer(Long etudiantId) {
		return dossierRepository.findByEtudiantId(etudiantId).orElseGet(() -> {
			Dossier nouveau = new Dossier();
			nouveau.setEtudiant(etudiantRepository.getReferenceById(etudiantId));
			return dossierRepository.save(nouveau);
		});
	}

	private DossierDto toDto(Dossier dossier) {
		return dossierMapper.toDto(dossier, completudeService.calculer(dossier));
	}
}

package com.postuli.backend.dossier.mapper;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.postuli.backend.dossier.Document;
import com.postuli.backend.dossier.Dossier;
import com.postuli.backend.dossier.dto.CompletudeDto;
import com.postuli.backend.dossier.dto.DocumentDto;
import com.postuli.backend.dossier.dto.DossierDto;
import com.postuli.backend.dossier.dto.DossierRequestDto;
import org.springframework.stereotype.Component;

/**
 * Transforme le dossier JPA en DTO, et recopie la requête de l'étudiante dans l'entité.
 * Doit être appelé dans une transaction (documents et listes sont chargés à la demande, LAZY).
 */
@Component
public class DossierMapper {

	public DossierDto toDto(Dossier dossier, CompletudeDto completude) {
		return new DossierDto(
				dossier.getId(),
				dossier.getCin(),
				dossier.getDateNaissance(),
				dossier.getLieuNaissance(),
				dossier.getTelephone(),
				dossier.getAdresse(),
				dossier.getBacSection(),
				dossier.getBacAnnee(),
				dossier.getBacMoyenne(),
				dossier.getLicence(),
				dossier.getParcours(),
				dossier.getEtablissementOrigine(),
				dossier.getMoyL1(),
				dossier.getMoyL2(),
				dossier.getMoyL3(),
				dossier.getMention(),
				dossier.getSession(),
				dossier.getNbRedoublements(),
				dossier.getAnneeObtention(),
				List.copyOf(dossier.getDomaines()),
				List.copyOf(dossier.getTypesSouhaites()),
				List.copyOf(dossier.getVilles()),
				dossier.getDocuments().stream().map(this::toDocumentDto).toList(),
				completude,
				dossier.getVersion(),
				dossier.getUpdatedAt());
	}

	public DocumentDto toDocumentDto(Document document) {
		return new DocumentDto(document.getId(), document.getType(), document.getNomFichier(), document.getTaille(),
				document.getUploadedAt());
	}

	/**
	 * Remplace le contenu du dossier par celui de la requête. Les textes sont nettoyés (espaces au début
	 * et à la fin, texte vide = null) ; les listes sont remplacées, sans doublons.
	 */
	public void appliquer(DossierRequestDto requete, Dossier dossier) {
		dossier.setCin(texte(requete.cin()));
		dossier.setDateNaissance(requete.dateNaissance());
		dossier.setLieuNaissance(texte(requete.lieuNaissance()));
		dossier.setTelephone(texte(requete.telephone()));
		dossier.setAdresse(texte(requete.adresse()));
		dossier.setBacSection(texte(requete.bacSection()));
		dossier.setBacAnnee(requete.bacAnnee());
		dossier.setBacMoyenne(requete.bacMoyenne());
		dossier.setLicence(texte(requete.licence()));
		dossier.setParcours(texte(requete.parcours()));
		dossier.setEtablissementOrigine(texte(requete.etablissementOrigine()));
		dossier.setMoyL1(requete.moyL1());
		dossier.setMoyL2(requete.moyL2());
		dossier.setMoyL3(requete.moyL3());
		dossier.setMention(texte(requete.mention()));
		dossier.setSession(texte(requete.session()));
		dossier.setNbRedoublements(requete.nbRedoublements());
		dossier.setAnneeObtention(requete.anneeObtention());
		remplacer(dossier.getDomaines(), requete.domaines() == null ? null : requete.domaines().stream().map(String::trim).toList());
		remplacer(dossier.getTypesSouhaites(), requete.typesSouhaites());
		remplacer(dossier.getVilles(), requete.villes() == null ? null : requete.villes().stream().map(String::trim).toList());
	}

	private static String texte(String valeur) {
		return valeur == null || valeur.isBlank() ? null : valeur.trim();
	}

	/** Vide la liste existante puis la remplit : Hibernate garde la même collection et met à jour la table liée. */
	private static <T> void remplacer(Set<T> cible, Collection<T> nouvelles) {
		cible.clear();
		if (nouvelles != null) {
			nouvelles.stream().filter(Objects::nonNull).forEach(cible::add);
		}
	}
}

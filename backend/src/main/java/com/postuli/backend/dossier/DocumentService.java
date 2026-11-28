package com.postuli.backend.dossier;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.postuli.backend.common.FichierInvalideException;
import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.dossier.dto.DocumentDto;
import com.postuli.backend.dossier.mapper.DossierMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/**
 * Téléversement et suppression des pièces du dossier (BF5).
 * Formats acceptés : PDF pour les pièces, PDF, JPEG ou PNG pour la CIN, JPEG ou PNG pour la photo ; 5 Mo maximum.
 * Le format est reconnu grâce aux premiers octets du fichier (sa « signature »), pas grâce à son nom :
 * un fichier texte renommé en .pdf est refusé.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DocumentService {

	/** Taille maximale d'un document : 5 Mo (même limite que spring.servlet.multipart.max-file-size). */
	static final long TAILLE_MAX = 5L * 1024 * 1024;

	private final DossierService dossierService;
	private final DocumentRepository documentRepository;
	private final StockageService stockageService;
	private final DossierMapper dossierMapper;

	/** Formats de fichier reconnus, avec leur signature (premiers octets) et leur extension sur le disque. */
	enum Format {
		PDF("pdf", MediaType.APPLICATION_PDF_VALUE, new byte[] {'%', 'P', 'D', 'F', '-'}),
		JPEG("jpg", MediaType.IMAGE_JPEG_VALUE, new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}),
		PNG("png", MediaType.IMAGE_PNG_VALUE, new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});

		final String extension;
		final String typeMime;
		private final byte[] signature;

		Format(String extension, String typeMime, byte[] signature) {
			this.extension = extension;
			this.typeMime = typeMime;
			this.signature = signature;
		}

		boolean correspond(byte[] debut) {
			return debut.length >= signature.length
					&& Arrays.equals(Arrays.copyOf(debut, signature.length), signature);
		}
	}

	/** Remplace le document du même type s'il existe (un seul document par type). */
	@Transactional
	public DocumentDto televerser(Long etudiantId, TypeDocument type, MultipartFile fichier) {
		Format format = verifier(type, fichier);
		Dossier dossier = dossierService.trouverOuCreer(etudiantId);

		Optional<Document> ancien = dossier.getDocuments().stream()
				.filter(document -> document.getType() == type)
				.findFirst();
		ancien.ifPresent(dossier::removeDocument);

		Document document = new Document();
		document.setType(type);
		document.setNomFichier(nomAffiche(fichier, type, format));
		document.setTaille(fichier.getSize());
		document.setChemin(stockageService.enregistrer(dossier.getId(), fichier, format.extension));
		dossier.addDocument(document);
		documentRepository.saveAndFlush(document);

		// L'ancien fichier n'est effacé qu'une fois la nouvelle ligne écrite en base
		ancien.ifPresent(vieux -> stockageService.supprimer(vieux.getChemin()));
		return dossierMapper.toDocumentDto(document);
	}

	/** Supprime un document de l'étudiante ; celui d'une autre étudiante est traité comme inexistant (404). */
	@Transactional
	public void supprimer(Long etudiantId, Long documentId) {
		Document document = documentRepository.findByIdAndDossierEtudiantId(documentId, etudiantId)
				.orElseThrow(() -> new RessourceIntrouvableException(
						"Aucun document avec l'identifiant " + documentId + " dans votre dossier."));
		document.getDossier().removeDocument(document);
		documentRepository.flush();
		stockageService.supprimer(document.getChemin());
	}

	/** Vérifie que le fichier est non vide, fait 5 Mo au plus et a un format accepté pour ce type de pièce. */
	private Format verifier(TypeDocument type, MultipartFile fichier) {
		if (fichier.isEmpty()) {
			throw new FichierInvalideException("Le fichier est vide.");
		}
		if (fichier.getSize() > TAILLE_MAX) {
			throw new FichierInvalideException("Le fichier dépasse la taille maximale de 5 Mo.");
		}
		Set<Format> acceptes = formatsAcceptes(type);
		Format format = detecter(fichier);
		if (format == null || !acceptes.contains(format)) {
			throw new FichierInvalideException("Format refusé pour " + type + " : formats acceptés "
					+ acceptes.stream().map(Enum::name).collect(Collectors.joining(", ")) + ".");
		}
		// Le type annoncé par le client doit être cohérent (octet-stream = client qui ne le précise pas)
		String annonce = fichier.getContentType();
		if (annonce != null && !annonce.equalsIgnoreCase(MediaType.APPLICATION_OCTET_STREAM_VALUE)
				&& !annonce.equalsIgnoreCase(format.typeMime)) {
			throw new FichierInvalideException("Le type annoncé (" + annonce + ") ne correspond pas au contenu du fichier ("
					+ format.typeMime + ").");
		}
		return format;
	}

	static Set<Format> formatsAcceptes(TypeDocument type) {
		return switch (type) {
			case PHOTO -> EnumSet.of(Format.JPEG, Format.PNG);
			case CIN -> EnumSet.of(Format.PDF, Format.JPEG, Format.PNG);
			default -> EnumSet.of(Format.PDF);
		};
	}

	private static Format detecter(MultipartFile fichier) {
		try (InputStream contenu = fichier.getInputStream()) {
			byte[] debut = contenu.readNBytes(8);
			return Arrays.stream(Format.values()).filter(f -> f.correspond(debut)).findFirst().orElse(null);
		} catch (IOException e) {
			throw new UncheckedIOException("Impossible de lire le fichier téléversé", e);
		}
	}

	/** Nom d'origine sans chemin (ex. « C:\\Users\\...\\cin.pdf » → « cin.pdf »), ou un nom par défaut. */
	private static String nomAffiche(MultipartFile fichier, TypeDocument type, Format format) {
		String nom = StringUtils.getFilename(StringUtils.cleanPath(String.valueOf(fichier.getOriginalFilename())));
		if (nom == null || nom.isBlank() || nom.equals("null")) {
			nom = type.name().toLowerCase() + "." + format.extension;
		}
		return nom.length() > 255 ? nom.substring(nom.length() - 255) : nom;
	}
}

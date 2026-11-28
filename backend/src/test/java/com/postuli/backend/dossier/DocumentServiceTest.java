package com.postuli.backend.dossier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import com.postuli.backend.common.FichierInvalideException;
import com.postuli.backend.common.RessourceIntrouvableException;
import com.postuli.backend.dossier.dto.DocumentDto;
import com.postuli.backend.dossier.mapper.DossierMapper;
import com.postuli.backend.etudiant.Etudiant;
import com.postuli.backend.etudiant.EtudiantRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;

/**
 * Teste le téléversement et la suppression des documents : base H2, et vrais fichiers écrits dans
 * target/test-uploads (profil test). Les fichiers sont fictifs : seuls leurs premiers octets sont réalistes.
 */
@DataJpaTest
@ActiveProfiles("test")
@Import({DocumentService.class, DossierService.class, DossierMapper.class, CompletudeService.class,
		StockageService.class})
class DocumentServiceTest {

	private static final byte[] PDF = "%PDF-1.7 contenu fictif".getBytes(StandardCharsets.US_ASCII);
	private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F'};
	private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0};

	@Autowired
	private DocumentService documentService;

	@Autowired
	private DossierService dossierService;

	@Autowired
	private DocumentRepository documentRepository;

	@Autowired
	private EtudiantRepository etudiantRepository;

	@Autowired
	private EntityManager entityManager;

	@Value("${postuli.storage.dir}")
	private String dossierStockage;

	private Long amiraId;
	private Long saraId;

	@BeforeEach
	void creerEtudiantes() {
		amiraId = etudiantRepository.save(etudiante("amira-doc@example.com")).getId();
		saraId = etudiantRepository.save(etudiante("sara-doc@example.com")).getId();
	}

	@Test
	void pdfAccepte_fichierEcritSurLeDisque_etPieceRetireeDesManquantes() {
		DocumentDto document = documentService.televerser(amiraId, TypeDocument.RELEVE_L3,
				fichier("C:\\Users\\test\\releve-l3.pdf", "application/pdf", PDF));

		assertThat(document.id()).isNotNull();
		assertThat(document.nomFichier()).isEqualTo("releve-l3.pdf");
		assertThat(document.taille()).isEqualTo(PDF.length);
		assertThat(document.uploadedAt()).isNotNull();
		assertThat(Files.exists(cheminSurDisque(document.id()))).isTrue();
		assertThat(dossierService.getDossier(amiraId).completude().piecesManquantes())
				.doesNotContain(TypeDocument.RELEVE_L3);
	}

	@Test
	void memeType_remplaceLAncienDocument_etEffaceSonFichier() {
		DocumentDto premier = documentService.televerser(amiraId, TypeDocument.CV, fichier("cv-v1.pdf", "application/pdf", PDF));
		Path premierFichier = cheminSurDisque(premier.id());
		entityManager.flush();
		entityManager.clear();

		DocumentDto second = documentService.televerser(amiraId, TypeDocument.CV, fichier("cv-v2.pdf", "application/pdf", PDF));

		assertThat(dossierService.getDossier(amiraId).documents()).singleElement()
				.satisfies(d -> assertThat(d.id()).isEqualTo(second.id()));
		assertThat(Files.exists(premierFichier)).isFalse();
		assertThat(Files.exists(cheminSurDisque(second.id()))).isTrue();
	}

	@Test
	void formatsAcceptes_selonLeTypeDePiece() {
		// CIN : PDF, JPEG ou PNG ; PHOTO : JPEG ou PNG
		assertThat(documentService.televerser(amiraId, TypeDocument.CIN, fichier("cin.jpg", "image/jpeg", JPEG)).id())
				.isNotNull();
		assertThat(documentService.televerser(amiraId, TypeDocument.PHOTO, fichier("photo.png", "image/png", PNG)).id())
				.isNotNull();

		// Image pour un relevé, PDF pour la photo : refusés
		assertThatThrownBy(() -> documentService.televerser(amiraId, TypeDocument.RELEVE_L1,
				fichier("releve.jpg", "image/jpeg", JPEG))).isInstanceOf(FichierInvalideException.class);
		assertThatThrownBy(() -> documentService.televerser(amiraId, TypeDocument.PHOTO,
				fichier("photo.pdf", "application/pdf", PDF))).isInstanceOf(FichierInvalideException.class);
	}

	@Test
	void fauxPdf_videOuTropGros_sontRefuses() {
		// Texte renommé en .pdf : la signature %PDF- est absente
		assertThatThrownBy(() -> documentService.televerser(amiraId, TypeDocument.DIPLOME,
				fichier("diplome.pdf", "application/pdf", "pas un pdf".getBytes(StandardCharsets.US_ASCII))))
				.isInstanceOf(FichierInvalideException.class);
		// Vrai PDF annoncé comme image : incohérent
		assertThatThrownBy(() -> documentService.televerser(amiraId, TypeDocument.CIN,
				fichier("cin.png", "image/png", PDF))).isInstanceOf(FichierInvalideException.class);
		assertThatThrownBy(() -> documentService.televerser(amiraId, TypeDocument.CV,
				fichier("vide.pdf", "application/pdf", new byte[0]))).isInstanceOf(FichierInvalideException.class);

		byte[] tropGros = Arrays.copyOf(PDF, (int) DocumentService.TAILLE_MAX + 1);
		assertThatThrownBy(() -> documentService.televerser(amiraId, TypeDocument.CV,
				fichier("gros.pdf", "application/pdf", tropGros)))
				.isInstanceOf(FichierInvalideException.class)
				.hasMessageContaining("5 Mo");
	}

	@Test
	void suppression_seulementDansSonPropreDossier() {
		DocumentDto document = documentService.televerser(amiraId, TypeDocument.CIN, fichier("cin.pdf", "application/pdf", PDF));
		Path fichierCin = cheminSurDisque(document.id());

		assertThatThrownBy(() -> documentService.supprimer(saraId, document.id()))
				.isInstanceOf(RessourceIntrouvableException.class);
		assertThat(Files.exists(fichierCin)).isTrue();

		documentService.supprimer(amiraId, document.id());

		assertThat(documentRepository.findById(document.id())).isEmpty();
		assertThat(Files.exists(fichierCin)).isFalse();
	}

	private Path cheminSurDisque(Long documentId) {
		return Path.of(dossierStockage).toAbsolutePath().resolve(documentRepository.findById(documentId).orElseThrow().getChemin());
	}

	private static MockMultipartFile fichier(String nom, String typeMime, byte[] contenu) {
		return new MockMultipartFile("fichier", nom, typeMime, contenu);
	}

	private static Etudiant etudiante(String email) {
		Etudiant etudiante = new Etudiant();
		etudiante.setNom("Test");
		etudiante.setPrenom("Fictive");
		etudiante.setEmail(email);
		etudiante.setPasswordHash("hash-de-test");
		return etudiante;
	}
}

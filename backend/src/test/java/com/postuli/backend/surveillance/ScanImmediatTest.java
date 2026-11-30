package com.postuli.backend.surveillance;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.postuli.backend.common.SiteInjoignableException;
import com.postuli.backend.demosite.AppelDemoPublieEvent;
import com.postuli.backend.demosite.SiteDemo;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Détection immédiate : la publication d'un appel scanne les sites concernés ; un site en panne n'arrête pas les autres. */
class ScanImmediatTest {

	private final SurveillanceService surveillance = mock(SurveillanceService.class);
	private final ScanImmediat scanImmediat = new ScanImmediat(surveillance);

	@Test
	void appelPublie_scanneChaqueSiteDuFauxSite_memeSiUnSiteNeRepondPas() {
		when(surveillance.idsSitesDemo(SiteDemo.ISET_B)).thenReturn(List.of(4L, 5L));
		when(surveillance.scanner(4L)).thenThrow(new SiteInjoignableException("hors ligne", null));

		scanImmediat.appelPublie(new AppelDemoPublieEvent(SiteDemo.ISET_B));

		verify(surveillance).scanner(4L);
		verify(surveillance).scanner(5L);
	}
}

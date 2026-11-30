package com.postuli.backend.demosite;

/**
 * Publié quand un appel est enregistré sur /demo/admin : le surveillant scanne alors tout de suite la page
 * des appels de ce site, sans attendre son passage planifié.
 */
public record AppelDemoPublieEvent(SiteDemo site) {
}

package org.Cry_Legende.sHCommandesProxy;

import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReglesTest {

    private static final String CONFIG = """
        commandes-refusees:
          - "/Velocity"
          - glist
          - velocity:server
          - lp info
        tab:
          defaut:
            commandes: ["/login", "hub"]
          guide:
            priorite: 1
            permission: ancien.tab.guide
            herite: defaut
            commandes: [kick]
          moderateur:
            priorite: 2
            herite: guide
            commandes: [ban]
          admin:
            priorite: 3
            herite: moderateur
            commandes: [send]
        """;

    private static Regles regles() {
        return Regles.depuis((Map<?, ?>) new Yaml().load(CONFIG));
    }

    @Test
    void uneCommandeRefuseeLEstQuelleQueSoitLaCasseEtLesArguments() {
        Regles r = regles();
        assertTrue(r.refuse("velocity"));
        assertTrue(r.refuse("VELOCITY dump"));
        assertTrue(r.refuse("glist all"));
        assertTrue(r.refuse("velocity:server"));
        assertTrue(r.refuse("lp info moi"));
        assertFalse(r.refuse("lp"));
        assertFalse(r.refuse("lp user"));
        assertFalse(r.refuse("server"));
        assertFalse(r.refuse("glistx"));
        assertFalse(r.refuse(""));
    }

    @Test
    void leGroupeDeLaPlusHautePrioriteEtSesHeritagesSontVisibles() {
        Regles r = regles();
        assertEquals(Set.of("login", "hub"), r.visibles(p -> false));
        assertEquals(Set.of("login", "hub", "kick"), r.visibles(p -> p.equals("ancien.tab.guide")));
        assertEquals(Set.of("login", "hub", "kick", "ban"),
            r.visibles(p -> p.equals("ancien.tab.guide") || p.equals("shcommandesproxy.tab.moderateur")));
        assertEquals(Set.of("login", "hub", "kick", "ban", "send"), r.visibles(p -> true));
    }

    @Test
    void sansGroupeDefautRienNEstPropose() {
        Regles r = Regles.depuis((Map<?, ?>) new Yaml().load("tab:\n  x:\n    commandes: [a]\n"));
        assertTrue(r.visibles(p -> false).isEmpty());
        assertEquals(Set.of("a"), r.visibles(p -> true));
    }

    @Test
    void unHeritageCycliqueNeBoucleJamais() {
        Regles r = Regles.depuis((Map<?, ?>) new Yaml().load(
            "tab:\n  defaut:\n    herite: a\n    commandes: [x]\n  a:\n    herite: defaut\n    commandes: [y]\n"));
        assertEquals(Set.of("x", "y"), r.visibles(p -> false));
    }

    @Test
    void unHeritageVersUnGroupeInconnuEstRefuse() {
        assertThrows(IllegalArgumentException.class, () -> Regles.depuis((Map<?, ?>) new Yaml().load(
            "tab:\n  defaut:\n    herite: absent\n    commandes: [x]\n")));
    }

    @Test
    void actifFauxNeRefuseRien() {
        Regles r = Regles.depuis((Map<?, ?>) new Yaml().load("actif: false\ncommandes-refusees: [glist]\n"));
        assertFalse(r.refuse("glist"));
    }
}

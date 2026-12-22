package org.Cry_Legende.sHCommandesProxy;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Règles de config.yml : les commandes du proxy refusées aux joueurs, et pour chaque groupe de joueurs les commandes
 * du proxy que la touche Tab leur propose.
 */
final class Regles {

    /** Nom du groupe de tous les joueurs. */
    static final String DEFAUT = "defaut";

    /**
     * Un groupe de Tab.
     *
     * @param priorite   le groupe de plus haute priorité parmi ceux dont le joueur a la permission est celui qui compte
     * @param permission permission du groupe (inutile pour {@value #DEFAUT})
     * @param herite     nom du groupe dont les commandes sont ajoutées, ou {@code null}
     */
    record Groupe(String nom, int priorite, String permission, String herite, List<String> commandes) {
    }

    private final boolean actif;
    private final List<String[]> refusees;
    private final Map<String, Groupe> groupes;

    private Regles(boolean actif, List<String[]> refusees, Map<String, Groupe> groupes) {
        this.actif = actif;
        this.refusees = List.copyOf(refusees);
        this.groupes = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(groupes));
    }

    boolean actif() {
        return actif;
    }

    int nombreRefusees() {
        return refusees.size();
    }

    Map<String, Groupe> groupes() {
        return groupes;
    }

    static Regles depuis(Map<?, ?> racine) {
        boolean actif = !"false".equalsIgnoreCase(String.valueOf(racine.get("actif")));
        List<String[]> refusees = new ArrayList<>();
        if (racine.get("commandes-refusees") instanceof List<?> liste) {
            for (Object o : liste) {
                String[] mots = mots(String.valueOf(o));
                if (mots.length > 0) {
                    refusees.add(mots);
                }
            }
        }
        Map<String, Groupe> groupes = new LinkedHashMap<>();
        if (racine.get("tab") instanceof Map<?, ?> tab) {
            for (Map.Entry<?, ?> e : tab.entrySet()) {
                String nom = String.valueOf(e.getKey()).toLowerCase(Locale.ROOT);
                Map<?, ?> g = e.getValue() instanceof Map<?, ?> m ? m : Map.of();
                List<String> commandes = new ArrayList<>();
                if (g.get("commandes") instanceof List<?> liste) {
                    for (Object o : liste) {
                        String c = nettoyer(String.valueOf(o));
                        if (!c.isEmpty()) {
                            commandes.add(c);
                        }
                    }
                }
                Object p = g.get("priorite");
                int priorite = p instanceof Number n ? n.intValue() : 0;
                Object perm = g.get("permission");
                String permission = perm == null || String.valueOf(perm).isBlank()
                    ? "shcommandesproxy.tab." + nom : String.valueOf(perm).trim();
                Object h = g.get("herite");
                String herite = h == null || String.valueOf(h).isBlank() ? null : String.valueOf(h).toLowerCase(Locale.ROOT);
                groupes.put(nom, new Groupe(nom, priorite, permission, herite, List.copyOf(commandes)));
            }
        }
        for (Groupe g : groupes.values()) {
            if (g.herite() != null && !groupes.containsKey(g.herite())) {
                throw new IllegalArgumentException("tab." + g.nom() + ".herite : le groupe « " + g.herite()
                    + " » n'existe pas");
            }
        }
        return new Regles(actif, refusees, groupes);
    }

    /**
     * La commande tapée (sans « / ») est-elle refusée ? Une règle de plusieurs mots (« velocity server ») refuse la
     * commande dont les premiers mots sont les siens ; majuscules sans importance.
     */
    boolean refuse(String commande) {
        if (!actif || refusees.isEmpty()) {
            return false;
        }
        String[] tapee = mots(commande);
        for (String[] regle : refusees) {
            if (regle.length > tapee.length) {
                continue;
            }
            boolean pareil = true;
            for (int i = 0; i < regle.length; i++) {
                if (!regle[i].equals(tapee[i])) {
                    pareil = false;
                    break;
                }
            }
            if (pareil) {
                return true;
            }
        }
        return false;
    }

    /**
     * Les règles de « commandes-refusees » dont le premier mot n'est une commande d'aucun plugin du proxy : elles ne
     * servent à rien et le staff peut les retirer.
     */
    List<String> sansCommande(Predicate<String> commandeDuProxy) {
        List<String> inutiles = new ArrayList<>();
        for (String[] regle : refusees) {
            if (!commandeDuProxy.test(regle[0])) {
                inutiles.add(String.join(" ", regle));
            }
        }
        return inutiles;
    }

    /**
     * Les commandes du proxy que Tab propose à un joueur : celles du groupe de plus haute priorité dont il a la
     * permission, avec celles des groupes dont il hérite ; sinon celles du groupe {@value #DEFAUT}.
     */
    Set<String> visibles(Predicate<String> aLaPermission) {
        Groupe choisi = null;
        int priorite = -1;
        for (Groupe g : groupes.values()) {
            if (g.nom().equals(DEFAUT) || g.priorite() <= priorite || !aLaPermission.test(g.permission())) {
                continue;
            }
            choisi = g;
            priorite = g.priorite();
        }
        Set<String> commandes = new HashSet<>();
        Groupe courant = choisi != null ? choisi : groupes.get(DEFAUT);
        Set<String> vus = new HashSet<>();
        while (courant != null && vus.add(courant.nom())) {
            commandes.addAll(courant.commandes());
            courant = courant.herite() == null ? null : groupes.get(courant.herite());
        }
        return commandes;
    }

    private static String[] mots(String texte) {
        String propre = nettoyer(texte);
        return propre.isEmpty() ? new String[0] : propre.split("\\s+");
    }

    private static String nettoyer(String texte) {
        String t = texte.trim().toLowerCase(Locale.ROOT);
        return t.startsWith("/") ? t.substring(1).trim() : t;
    }
}

package org.Cry_Legende.sHCommandesProxy;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.slf4j.Logger;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Textes de messages.yml. Une clé absente du fichier reprend le texte livré dans le jar. Codes couleur &amp;, et les
 * valeurs insérées par {nom} ne sont jamais lues comme des codes couleur.
 */
final class Textes {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private final Map<String, String> textes;

    private Textes(Map<String, String> textes) {
        this.textes = textes;
    }

    /** Lit messages.yml (créé et complété depuis le jar). Un fichier illisible lève une exception. */
    static Textes charger(Path dossier, Logger logger) throws IOException {
        String texte = Lecture.lire(dossier, "messages.yml", logger);
        Map<String, String> fusion = new HashMap<>(aplatir(new Yaml().load(FusionYaml.lecteur(Lecture.jar("messages.yml")))));
        fusion.putAll(aplatir(new Yaml().load(FusionYaml.lecteur(texte))));
        return new Textes(Map.copyOf(fusion));
    }

    /** Comme {@link #charger}, mais un fichier illisible donne les textes du jar (démarrage). */
    static Textes chargerOuDefaut(Path dossier, Logger logger) {
        try {
            return charger(dossier, logger);
        } catch (IOException | RuntimeException e) {
            logger.error("messages.yml illisible, textes par defaut utilises", e);
            try {
                return new Textes(Map.copyOf(aplatir(new Yaml().load(FusionYaml.lecteur(Lecture.jar("messages.yml"))))));
            } catch (IOException ioe) {
                return new Textes(Map.of());
            }
        }
    }

    private static Map<String, String> aplatir(Object charge) {
        Map<String, String> sortie = new HashMap<>();
        if (charge instanceof Map<?, ?> map) {
            map.forEach((cle, valeur) -> {
                if (valeur != null) {
                    sortie.put(String.valueOf(cle), String.valueOf(valeur));
                }
            });
        }
        return sortie;
    }

    /** Texte brut, codes couleur non appliqués. */
    String raw(String cle) {
        return textes.getOrDefault(cle, cle);
    }

    /** Message prêt à envoyer ; chaque paire de {@code valeurs} remplace {nom} par sa valeur. */
    Component get(String cle, String... valeurs) {
        Component message = LEGACY.deserialize(textes.getOrDefault(cle, cle));
        for (int i = 0; i + 1 < valeurs.length; i += 2) {
            message = message.replaceText(TextReplacementConfig.builder()
                .matchLiteral("{" + valeurs[i] + "}").replacement(valeurs[i + 1]).build());
        }
        return message;
    }
}

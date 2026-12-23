package org.Cry_Legende.sHCommandesProxy;

import org.slf4j.Logger;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

/** Lecture des fichiers YAML du dossier de données, créés depuis le jar et complétés de ses options nouvelles. */
final class Lecture {

    private Lecture() {
    }

    /**
     * Texte de {@code nom} dans le dossier de données, créé depuis le jar s'il manque. Les options du jar absentes du
     * fichier y sont ajoutées (texte et commentaires du jar, rien d'autre ne change), sauf dans les sections de contenu
     * {@code contenus}. Un fichier qui n'est pas du YAML valide lève une exception et n'est pas touché.
     */
    static String lire(Path dossier, String nom, Logger logger, String... contenus) throws IOException {
        Path fichier = dossier.resolve(nom);
        String jar = jar(nom);
        if (!Files.exists(fichier)) {
            Files.createDirectories(dossier);
            Files.writeString(fichier, jar, StandardCharsets.UTF_8);
            Fichiers.commeLeDossier(fichier);
            logger.info("{} cree avec les valeurs par defaut.", nom);
            return jar;
        }
        String texte = Files.readString(fichier, StandardCharsets.UTF_8);
        if (!texte.isEmpty() && texte.charAt(0) == '\uFEFF') {
            texte = texte.substring(1);
        }
        // Erreur de syntaxe : levée ici, avant toute écriture
        new Yaml().load(FusionYaml.lecteur(texte));
        FusionYaml.Resultat fusion = FusionYaml.completer(texte, jar, List.of(contenus));
        if (fusion.erreur != null) {
            logger.warn("{} : options nouvelles non ajoutees ({}).", nom, fusion.erreur);
        } else if (!fusion.ajouts.isEmpty()) {
            try {
                Files.writeString(fichier, fusion.texte, StandardCharsets.UTF_8,
                    StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING);
                logger.info("{} : {} option(s) ajoutee(s) : {}", nom, fusion.ajouts.size(),
                    String.join(", ", fusion.ajouts));
            } catch (IOException e) {
                logger.warn("{} : ecriture impossible ({}).", nom, e.getMessage());
            }
            return fusion.texte;
        }
        return texte;
    }

    /** Texte du fichier livré dans le jar. */
    static String jar(String nom) throws IOException {
        try (InputStream in = Lecture.class.getResourceAsStream("/" + nom)) {
            if (in == null) {
                throw new IOException(nom + " absent du jar");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}

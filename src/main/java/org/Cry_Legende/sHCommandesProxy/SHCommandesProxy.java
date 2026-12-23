package org.Cry_Legende.sHCommandesProxy;

import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.event.PostOrder;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.command.CommandExecuteEvent;
import com.velocitypowered.api.event.command.PlayerAvailableCommandsEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import org.slf4j.Logger;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Plugin(
    id = "shcommandesproxy",
    name = "SHCommandesProxy",
    version = "1.0.0",
    description = "Commandes du proxy : celles que la touche Tab propose à chaque joueur selon ses permissions, et celles qui lui sont refusées.",
    authors = {"Cry_Legende"}
)
public class SHCommandesProxy {

    private static final String ADMIN = "shcommandesproxy.admin";
    private static final String CONTOURNER_COMMANDES = "shcommandesproxy.bypass.commandes";
    private static final String CONTOURNER_TAB = "shcommandesproxy.bypass.tab";
    private static final List<String> SOUS_COMMANDES = List.of("status", "reload");

    private final ProxyServer proxy;
    private final Logger logger;
    private final Path dossier;
    private volatile Regles regles;
    private volatile Textes textes;

    @Inject
    public SHCommandesProxy(ProxyServer proxy, Logger logger, @DataDirectory Path dossier) {
        this.proxy = proxy;
        this.logger = logger;
        this.dossier = dossier;
    }

    @Subscribe
    public void onInit(ProxyInitializeEvent event) {
        textes = Textes.chargerOuDefaut(dossier, logger);
        proxy.getCommandManager().register(
            proxy.getCommandManager().metaBuilder("shcommandesproxy").plugin(this).build(), new Commande());
        try {
            regles = lire();
            logger.info("{} commande(s) refusee(s), {} groupe(s) de Tab{}.", regles.nombreRefusees(),
                regles.groupes().size(), regles.actif() ? "" : " (actif: false : rien n'est applique)");
        } catch (IOException | RuntimeException e) {
            logger.error("config.yml illisible : aucune regle appliquee jusqu'a /shcommandesproxy reload", e);
        }
    }

    private Regles lire() throws IOException {
        Object charge = new Yaml().load(FusionYaml.lecteur(
            Lecture.lire(dossier, "config.yml", logger, "commandes-refusees", "tab")));
        return Regles.depuis(charge instanceof Map<?, ?> m ? m : Map.of());
    }

    private String recharger() {
        Textes neufs;
        try {
            neufs = Textes.charger(dossier, logger);
        } catch (IOException | RuntimeException e) {
            return echec("messages.yml", e);
        }
        Regles neuves;
        try {
            neuves = lire();
        } catch (IOException | RuntimeException e) {
            return echec("config.yml", e);
        }
        textes = neufs;
        regles = neuves;
        logger.info("Configuration rechargee : {} commande(s) refusee(s), {} groupe(s) de Tab.",
            neuves.nombreRefusees(), neuves.groupes().size());
        return null;
    }

    private String echec(String fichier, Exception e) {
        String erreur = String.valueOf(e.getMessage()).replace("&", "").replaceAll("\\s+", " ").trim();
        logger.warn("{} illisible, configuration inchangee : {}", fichier, erreur);
        return fichier + "\u0000" + erreur;
    }

    /** Commande du proxy refusée : le joueur lit le même texte que pour une commande qui n'existe pas. */
    @Subscribe(order = PostOrder.FIRST)
    public void onCommande(CommandExecuteEvent event) {
        Regles r = regles;
        if (r == null || !r.actif() || !(event.getCommandSource() instanceof Player joueur)) {
            return;
        }
        String ligne = event.getCommand().trim();
        String racine = ligne.split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        // Une commande d'un serveur de jeu n'est pas du ressort du proxy
        if (racine.isEmpty() || !proxy.getCommandManager().hasCommand(racine) || !r.refuse(ligne)
            || joueur.hasPermission(CONTOURNER_COMMANDES)) {
            return;
        }
        event.setResult(CommandExecuteEvent.CommandResult.denied());
        joueur.sendMessage(textes.get("commande-refusee"));
    }

    /** Tab : les commandes du proxy que le groupe du joueur ne propose pas sont retirées de sa liste. */
    @Subscribe(order = PostOrder.FIRST)
    public void onTab(PlayerAvailableCommandsEvent event) {
        Regles r = regles;
        Player joueur = event.getPlayer();
        if (r == null || !r.actif() || joueur.hasPermission(CONTOURNER_TAB)) {
            return;
        }
        Set<String> visibles = r.visibles(joueur::hasPermission);
        Collection<String> duProxy = proxy.getCommandManager().getAliases();
        event.getRootNode().getChildren().removeIf(enfant -> {
            String nom = enfant.getName().toLowerCase(Locale.ROOT);
            return duProxy.contains(nom) && !visibles.contains(nom);
        });
    }

    // ------------------------------------------------------------------ /shcommandesproxy

    private final class Commande implements SimpleCommand {

        @Override
        public void execute(Invocation invocation) {
            CommandSource source = invocation.source();
            String[] args = invocation.arguments();
            List<String> permises = permises(source);
            if (permises.isEmpty()) {
                source.sendMessage(textes.get("no-permission"));
                return;
            }
            String sous = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
            if (!permises.contains(sous)) {
                source.sendMessage(textes.get("usage", "sous-commandes", String.join("|", permises)));
                return;
            }
            if (sous.equals("reload")) {
                String erreur = recharger();
                if (erreur != null) {
                    String[] morceaux = erreur.split("\u0000", 2);
                    source.sendMessage(textes.get("reload-erreur", "fichier", morceaux[0], "erreur", morceaux[1]));
                } else {
                    source.sendMessage(textes.get("reload-fait", "refusees", String.valueOf(regles.nombreRefusees()),
                        "groupes", String.valueOf(regles.groupes().size())));
                }
                return;
            }
            Regles r = regles;
            if (r == null) {
                source.sendMessage(textes.get("status-illisible"));
                return;
            }
            if (!r.actif()) {
                source.sendMessage(textes.get("status-coupe"));
            }
            source.sendMessage(textes.get("status-refusees", "refusees", String.valueOf(r.nombreRefusees())));
            List<String> inutiles = r.sansCommande(racine -> proxy.getCommandManager().hasCommand(racine));
            if (!inutiles.isEmpty()) {
                source.sendMessage(textes.get("status-inutiles", "nombre", String.valueOf(inutiles.size()),
                    "regles", String.join(", ", inutiles)));
            }
            for (Regles.Groupe g : r.groupes().values()) {
                source.sendMessage(textes.get("status-groupe", "nom", g.nom(), "priorite", String.valueOf(g.priorite()),
                    "permission", g.nom().equals(Regles.DEFAUT) ? "-" : g.permission(),
                    "commandes", String.valueOf(g.commandes().size()), "herite", g.herite() == null ? "-" : g.herite()));
            }
        }

        private List<String> permises(CommandSource source) {
            List<String> liste = new ArrayList<>();
            for (String s : SOUS_COMMANDES) {
                if (source.hasPermission(ADMIN + "." + s) || source.hasPermission(ADMIN)) {
                    liste.add(s);
                }
            }
            return liste;
        }

        @Override
        public List<String> suggest(Invocation invocation) {
            String[] args = invocation.arguments();
            if (args.length > 1) {
                return List.of();
            }
            String debut = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
            return permises(invocation.source()).stream().filter(s -> s.startsWith(debut)).toList();
        }

        @Override
        public boolean hasPermission(Invocation invocation) {
            return !permises(invocation.source()).isEmpty();
        }
    }
}

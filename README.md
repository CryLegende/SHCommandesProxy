<div align="center">

<img src="assets/logo.png" alt="SkyHand" width="140">

# SHCommandesProxy

*Commandes du proxy : celles que la touche Tab propose à chaque joueur selon ses permissions, et celles qui lui sont refusées.*

<img src="https://img.shields.io/badge/Velocity-3.5.1-f2a900?style=for-the-badge" alt="Velocity 3.5.1"> <img src="https://img.shields.io/badge/Java-25-e76f00?style=for-the-badge" alt="Java 25"> <img src="https://img.shields.io/badge/SkyHand-Proxy-3aa655?style=for-the-badge" alt="SkyHand Proxy">

</div>

---

## Présentation

Velocity propose en Tab et laisse taper les commandes de tous ses plugins, même à un joueur qui n'a pas le droit de les utiliser : chaque plugin décide pour lui-même s'il montre sa commande. Ce plugin règle ça pour les commandes du proxy, à un seul endroit.

- **Tab** : chaque joueur ne voit que les commandes du proxy de son groupe. Le groupe est celui de plus haute priorité dont il a la permission, avec les commandes du groupe dont il hérite ; sans permission, le groupe `defaut`. Les commandes des serveurs de jeu ne sont pas touchées.
- **Commandes refusées** : une commande du proxy de la liste `commandes-refusees` est refusée à tout joueur, qui lit le même texte qu'une commande qui n'existe pas. Une commande d'un serveur de jeu n'est jamais concernée, et la console non plus.
- `/shcommandesproxy status` donne les groupes et signale les règles de `commandes-refusees` qui ne correspondent à aucune commande du proxy (elles ne servent à rien et se retirent). `/shcommandesproxy reload` applique un changement à chaud ; un fichier illisible annule le rechargement et l'ancienne configuration reste en place.

Prévu pour : **Proxy** (pas encore installé).

## Dépendances

Un plugin de permissions sur le proxy (LuckPerms) pour les groupes de Tab.

## Commandes

| Commande | Alias | Description | Permission |
|---|---|---|---|
| `/shcommandesproxy status` | — | Les commandes refusées, celles qui n'ont aucun effet et les groupes de Tab. | `shcommandesproxy.admin.status` |
| `/shcommandesproxy reload` | — | Relit `config.yml` et `messages.yml`. | `shcommandesproxy.admin.reload` |

`/shcommandesproxy` marche aussi depuis la console, qui n'a besoin d'aucune permission.

## Permissions

Velocity ne déclare pas de permissions : elles s'accordent avec le plugin de permissions du proxy (LuckPerms).

| Permission | Description | Par défaut |
|---|---|---|
| `shcommandesproxy.admin` | Toute l'administration (donne les deux permissions suivantes). | `false` |
| `shcommandesproxy.admin.status` | `/shcommandesproxy status`. | `false` |
| `shcommandesproxy.admin.reload` | `/shcommandesproxy reload`. | `false` |
| `shcommandesproxy.bypass.commandes` | Peut taper les commandes de `commandes-refusees`. | `false` |
| `shcommandesproxy.bypass.tab` | Voit toutes les commandes du proxy en Tab. | `false` |
| `shcommandesproxy.tab.<groupe>` | Fait partie du groupe de Tab de ce nom (la permission de chaque groupe se change dans `config.yml`). | `false` |

## Configuration

Fichiers par défaut, avec des valeurs d'exemple. Cliquez sur un fichier pour l'ouvrir :

<pre>
plugins/shcommandesproxy/
├── <a href="src/main/resources/config.yml">config.yml</a>     commandes refusées et groupes de Tab
└── <a href="src/main/resources/messages.yml">messages.yml</a>   textes
</pre>

## Compilation

Java 25 et Maven :

```bash
mvn clean package
```

Le jar est généré dans `target/`.

---

<div align="center">

<sub>Développé par <b>Cry_Legende</b> pour le serveur <b>SkyHand</b> · Tous droits réservés</sub>

</div>

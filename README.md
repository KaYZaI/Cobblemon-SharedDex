# Cobblemon SharedDex

Mod **Fabric 1.21.1** (Loader `0.20.1`) conçu pour **Cobblemon 1.8.4F** qui permet à un groupe d'amis de compléter ensemble le **National Dex** et un **Living Dex** partagé.

## Fonctionnalités

### 1. Pokédex synchronisé au serveur *(silencieux)*
- Le Pokédex est synchronisé en temps réel sur l'ensemble du serveur : dès qu'un joueur **scanne, rencontre, capture, fait évoluer ou obtient** un Pokémon (espèces, formes, genres, shiny, aspects, niveau max), l'entrée est enregistrée dans la banque globale du monde (`world/data/cobblemon_shareddex_pokedex.dat`) puis poussée silencieusement vers tous les joueurs connectés.
- À la connexion d'un joueur, son Pokédex existant est fusionné avec le Pokédex global et il récupère automatiquement tout ce qui a été débloqué pendant son absence.

### 2. PC Global partagé en temps réel *(onglet intégré au PC)*
- En ouvrant n'importe quel **bloc PC physique** de Cobblemon, deux boutons flottants apparaissent au-dessus du PC : **PC Perso** et **PC Global**.
- L'accès au PC Global est strictement lié au bloc PC physique utilisé (via `ProximityPCLink` de Cobblemon) — aucune commande de PC à distance.
- Les boîtes du PC Global possèdent une **teinte jaune dédiée et verrouillée** (non modifiable) pour les distinguer immédiatement du PC personnel.
- Tous les joueurs qui consultent le PC Global en même temps voient les ajouts, retraits, déplacements, échanges, tris et renommages de boîtes **en temps réel**.
- **50 boîtes** par défaut (1 500 emplacements, configurable), sauvegardées dans `world/data/cobblemon_shareddex_global_pc.dat`.
- La libération (*Release*) de Pokémon dans le PC Global est autorisée par défaut (désactivable dans la config si besoin).

## Installation

1. Téléchargez ou récupérez le fichier compilé : `build/libs/cobblemon-shareddex-1.0.1.jar`
2. Placez-le dans le dossier `mods/` du **serveur** **et** de chaque **client**.
3. Prérequis :
   - Minecraft `1.21.1`
   - Fabric Loader `0.20.1` (ou `>=0.16.0`)
   - Fabric API
   - Cobblemon `1.8.4F` (`>=1.8.0`)

## Configuration (`config/cobblemon_shareddex.json`)

Généré automatiquement au premier lancement :

```json
{
  "syncPokedex": true,
  "mergeExistingPokedexOnJoin": true,
  "enableGlobalPc": true,
  "globalPcBoxCount": 50,
  "allowGlobalPcRelease": true
}
```

- `syncPokedex` : active/désactive la synchronisation globale du Pokédex.
- `mergeExistingPokedexOnJoin` : fusionne automatiquement les entrées déjà débloquées par les joueurs lorsqu'ils rejoignent un monde existant.
- `enableGlobalPc` : active/désactive l'onglet PC Global.
- `globalPcBoxCount` : nombre de boîtes du PC Global (`1` à `200`, `50` par défaut).
- `allowGlobalPcRelease` : autorise ou bloque le bouton *Release* dans le PC Global.

## Commandes administrateur (OP niveau 2)

- `/shareddex info` — Affiche le nombre d'espèces dans le Pokédex Global, le nombre de Pokémon/boîtes dans le PC Global et le nombre de joueurs qui le consultent.
- `/shareddex resync` — Force une fusion complète de tous les Pokédex connectés + des Pokémon présents dans le PC Global, puis renvoie une synchronisation complète à tous les joueurs connectés.

## Compiler depuis les sources

Nécessite un JDK 21+ (le bytecode généré cible Java 21) :

```bash
./gradlew build
```

Le `.jar` prêt à l'emploi est généré dans `build/libs/cobblemon-shareddex-1.0.1.jar`.

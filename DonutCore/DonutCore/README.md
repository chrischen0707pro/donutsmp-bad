# DonutCore (Paper 26.3)

A DonutSMP-style core plugin: money + shards, auction house, shop, sell menu, RTP, TPA, homes,
bounties, AFK-zone shards, and a live sidebar scoreboard.

## Build
Requires JDK 25 and Gradle (or add the Gradle wrapper: `gradle wrapper`).

    gradle build

The jar is in `build/libs/DonutCore-1.0.0.jar`. Drop it in your server's `plugins/` folder.

## First-time setup
1. Stand where you want spawn: `/setspawn`
2. Stand in your AFK zone (a pad/room): `/setafk`  (players there earn shards)
3. Edit `plugins/DonutCore/config.yml`, then `/donutcore reload`

## Commands
| Command | What it does |
|---|---|
| /bal, /pay, /baltop | Money (accepts 1k / 2.5m / 1b) |
| /shards | Shard balance |
| /shop | Category shop (left=1, right=16, shift=64) |
| /sell, /sell hand | Sell menu: drop items in, close to cash out |
| /ah, /ah sell <price>, /ah mine, /ah claim | Auction house (5% tax, 48h, configurable) |
| /rtp | Random teleport |
| /spawn, /afk | Teleports |
| /tpa, /tpaccept, /tpdeny | Teleport requests |
| /sethome, /home, /delhome | Homes |
| /bounty <player> <amount>, /bounty list | Bounties (paid on kill) |
| /stats | Kills, deaths, playtime... |
| /eco, /setspawn, /setafk, /donutcore reload | Admin (donutcore.admin) |

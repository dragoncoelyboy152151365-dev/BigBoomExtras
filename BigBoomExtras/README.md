# BigBoomExtras

A Fabric mod for **Minecraft 1.21.11** (Mounts of Mayhem) that adds a devastating **Black Hole** ability.

---

## 🌑 The Black Hole

### Getting the item

Use the command (requires operator / permission level 2):

```
/bigboomextras <playerName> blackhole <amount> <true|false>
```

| Argument | Description |
|---|---|
| `playerName` | The online player to give the snowball(s) to |
| `amount` | How many snowballs to give (1–64) |
| `true / false` | **true** = Block Pickup ON · **false** = Block Pickup OFF |

**Example:**
```
/bigboomextras Steve blackhole 3 true
```

This gives Steve 3 snowballs named **BLACKHOLE** (bold black text).

---

### Throwing it

Right-click to throw the BLACKHOLE snowball like a normal snowball.  
When it lands it **instantly summons a Black Hole** at the impact point.

---

### What the Black Hole does

| Phase | Effect |
|---|---|
| **Spawn** | 10-block wide explosion at the landing spot |
| **Structure** | Black concrete sphere (radius 3) with a spinning orange concrete ring and orange stained glass pane border |
| **Gravity** | Continuously drags all mobs & entities within **30 blocks** toward the centre |
| **Damage** | Entities within 5 blocks take ongoing damage while inside |
| **Block Pickup (ON only)** | Gradually absorbs nearby blocks into the void |
| **After 7 seconds – Collapse** | Massive **power-15 explosion**, flings everything outward at high velocity, deals **40 damage** to all caught entities. If Block Pickup was ON, the absorbed blocks are scattered outward. |

---

## 🛠️ Building & Development

### Requirements

- Java 21
- Gradle (wrapper included)

### GitHub Codespaces (recommended)

1. Open the repo in GitHub Codespaces – the `.devcontainer` will set up Java 21 automatically.
2. Run `./gradlew build` to compile.
3. Output JAR will be in `build/libs/`.

### Local build

```bash
./gradlew build
```

Copy the resulting `.jar` from `build/libs/` into your Fabric `mods/` folder.

---

## 📦 Dependencies

- [Fabric API](https://modrinth.com/mod/fabric-api)
- Minecraft 1.21.11

---

## ⚠️ Warning

The Black Hole is **extremely destructive** – use it in creative worlds or with care on survival servers. Block Pickup ON mode will eat the terrain!

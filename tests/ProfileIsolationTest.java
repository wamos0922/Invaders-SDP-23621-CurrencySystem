import engine.*;
import engine.soundEngine.Sound;
import engine.soundEngine.SoundManager;
import entity.Ship.ShipType;
import item.ItemSystem;
import shop.Currency;
import shop.ShopCatalog;
import shop.Skin;
import shop.ShapeSkin;
import skilltree.ShardType;
import skilltree.ShardWallet;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/** GOG-111: exercise the real save managers across fresh game processes. */
public final class ProfileIsolationTest {
    private static int checks;

    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }

    private static void buy(PurchaseManager shop, String id) {
        check(shop.purchase(ShopCatalog.findById(id), Currency.COINS)
                == PurchaseManager.PurchaseResult.SUCCESS, "purchase " + id);
    }

    private static StorySaveManager.Slot find(String name) throws Exception {
        return StorySaveManager.list().stream().filter(s -> s.name.equals(name))
                .findFirst().orElseThrow();
    }

    private static void volume(Sound.Category category, float expected) {
        check(Math.abs(SoundManager.getInstance().getVolume(category) - expected) < .001f,
                "saved volume " + category);
    }

    private static List<Object> cachedManagers() {
        return List.of(Core.getAchievementManager(), CurrencyManager.getInstance(),
                DiamondManager.getInstance(), StaminaManager.getInstance(),
                PurchaseManager.getInstance(), ItemLoadout.getInstance(),
                ShardWallet.getInstance(), skilltree.SkillTreeProgress.getInstance(),
                ChallengeRewards.getInstance(), ShardSpace.getInstance());
    }

    private static void checkNewManagers(List<Object> previous) {
        List<Object> now = cachedManagers();
        for (int i = 0; i < now.size(); i++)
            check(now.get(i) != previous.get(i), "new profile manager: " + now.get(i).getClass().getSimpleName());
    }

    private static void child(String phase) throws Exception {
        if (phase.equals("switch")) {
            exercise("write");
            List<Object> alice = cachedManagers();
            ProfileSession.leaveForSelection();
            check(ProfileSession.getActive() == null, "back clears active profile");
            exercise("fresh");
            checkNewManagers(alice);
            List<Object> bob = cachedManagers();
            ProfileSession.leaveForSelection();
            exercise("reload");
            checkNewManagers(bob);
            ProfileSession.leaveForSelection();
            check(ProfileSession.getActive() == null, "can return to selector again");
        } else {
            exercise(phase);
        }
        SoundManager.getInstance().dispose();
        System.out.println(phase + ": " + checks + " checks passed");
    }

    private static void exercise(String phase) throws Exception {
        StorySaveManager.Slot slot = phase.equals("reload") ? find("Alice")
                : StorySaveManager.create(phase.equals("write") ? "Alice" : "Bob");
        ProfileSession.activate(slot);
        SoundManager.getInstance().loadProfileVolumes();
        PurchaseManager shop = PurchaseManager.getInstance();
        FileManager files = Core.getFileManager();
        if (phase.equals("write")) {
            CurrencyManager.getInstance().addCoins(10000);
            DiamondManager.getInstance().addDiamonds(11);
            check(ShardWallet.getInstance().add(ShardType.COMMON, 7), "save shards");
            buy(shop, "ship_fast_move");
            buy(shop, "skin_crimson_hull");
            buy(shop, "shape_fast_move_jet");
            buy(shop, "upgrade_magnet");
            buy(shop, "effect_comet_trail");
            check(shop.selectShip(ShipType.FAST_MOVE), "select ship");
            check(shop.selectSkin(Skin.CRIMSON_HULL), "select colour");
            check(shop.selectShape(ShipType.FAST_MOVE, ShapeSkin.FAST_MOVE_JET), "select shape");
            check(ItemSystem.isOwned("magnet"), "equipment bridge owns item");
            check(ItemLoadout.getInstance().equip(ItemLoadout.Mode.STORY, 0, "magnet"), "equip item");
            PlayerProfile stats = files.loadPlayerProfile();
            stats.recordEnemyDefeated();
            stats.unlockAchievement("isolation-test");
            files.savePlayerProfile(stats);
            files.saveHighScores(List.of(new Score("AAA", 1234)));
            check(LevelRewards.claim(40) != null, "claim final story reward");
            SoundManager.getInstance().setVolume(Sound.Category.BGM, .2f);
            SoundManager.getInstance().setVolume(Sound.Category.SFX, .3f);
            ProfileSession.updateCheckpoint(StorySaveManager.checkpoint(slot,
                    new GameState(17, 1234, 3, 0, 0, 0), false));
            for (String name : List.of("shop-owned", "equipment", "item-loadout",
                    "player-profile", "scores", "audio-settings")) {
                check(Files.isRegularFile(ProfileSession.getSaveDirectory().resolve(name)),
                        "file inside active profile: " + name);
            }
        } else if (phase.equals("fresh")) {
            check(!slot.started && slot.level == 1, "fresh story");
            check(CurrencyManager.getInstance().getCoins() == 0, "fresh coins");
            check(DiamondManager.getInstance().getDiamonds() == 0, "fresh diamonds");
            check(ShardWallet.getInstance().get(ShardType.COMMON) == 0, "fresh shards");
            check(shop.getSelectedShip() == ShipType.STANDARD, "default ship");
            check(shop.getSelectedSkin() == Skin.CLASSIC, "default colour");
            check(shop.getSelectedShape(ShipType.FAST_MOVE) == null, "default shape");
            check(!shop.isShipUnlocked(ShipType.FAST_MOVE), "ship still locked");
            check(!shop.isSkinUnlocked(Skin.CRIMSON_HULL), "colour still locked");
            check(!shop.isShapeUnlocked(ShapeSkin.FAST_MOVE_JET), "shape still locked");
            check(!shop.isOwned(ShopCatalog.findById("effect_comet_trail")), "effect not shared");
            check(!shop.isOwned(ShopCatalog.findById("upgrade_magnet")), "upgrade not shared");
            check(!ItemSystem.isOwned("magnet"), "equipment not shared");
            check(ItemLoadout.getInstance().getEquipped(ItemLoadout.Mode.STORY).isEmpty(), "empty loadout");
            check(files.loadPlayerProfile().getTotalEnemiesKilled() == 0, "fresh stats");
            check(!files.loadPlayerProfile().isAchievementUnlocked("isolation-test"), "fresh achievements");
            check(files.loadHighScores().isEmpty(), "fresh scores");
            check(!LevelRewards.isClaimed(40), "fresh reward ledger");
            volume(Sound.Category.BGM, .5f);
            volume(Sound.Category.SFX, .7f);
            // Bob's own changes must not overwrite Alice's save.
            CurrencyManager.getInstance().addCoins(1000);
            buy(shop, "ship_fast_attack");
            check(shop.selectShip(ShipType.FAST_ATTACK), "Bob selects his ship");
            SoundManager.getInstance().setVolume(Sound.Category.BGM, .9f);
        } else {
            check(slot.started && slot.level == 17, "original story checkpoint");
            check(CurrencyManager.getInstance().getCoins() > 0, "original coins");
            check(DiamondManager.getInstance().getDiamonds() == 14, "original diamonds");
            check(ShardWallet.getInstance().get(ShardType.COMMON) == 7, "original shards");
            check(shop.getSelectedShip() == ShipType.FAST_MOVE, "original ship restored");
            check(!shop.isShipUnlocked(ShipType.FAST_ATTACK), "Bob's ship not shared");
            check(shop.getSelectedSkin() == Skin.CRIMSON_HULL, "original colour restored");
            check(shop.getSelectedShape(ShipType.FAST_MOVE) == ShapeSkin.FAST_MOVE_JET, "original shape restored");
            check(shop.isOwned(ShopCatalog.findById("effect_comet_trail")), "original effect restored");
            check(shop.isOwned(ShopCatalog.findById("upgrade_magnet")), "original upgrade restored");
            check(ItemSystem.isOwned("magnet"), "original equipment restored");
            check(ItemLoadout.getInstance().getEquipped(ItemLoadout.Mode.STORY).equals(List.of("magnet")), "original loadout restored");
            check(files.loadPlayerProfile().getTotalEnemiesKilled() == 1, "original stats restored");
            check(files.loadPlayerProfile().isAchievementUnlocked("isolation-test"), "original achievement restored");
            check(files.loadHighScores().size() == 1 && files.loadHighScores().get(0).getScore() == 1234,
                    "original score restored");
            check(LevelRewards.isClaimed(40), "original reward claim restored");
            volume(Sound.Category.BGM, .2f);
            volume(Sound.Category.SFX, .3f);
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 1) { child(args[0]); return; }
        Path root = Files.createTempDirectory("profile-isolation-");
        try {
            // Isolate even the old, incorrect save paths. Never let a failing
            // regression test write into the user's real compiled-game folder.
            Path original = Paths.get(Core.class.getProtectionDomain().getCodeSource()
                    .getLocation().toURI());
            Path classes = root.resolve("classes");
            try (Stream<Path> paths = Files.walk(original)) {
                for (Path path : (Iterable<Path>) paths::iterator) {
                    Path dest = classes.resolve(original.relativize(path));
                    if (Files.isDirectory(path)) Files.createDirectories(dest);
                    else if (path.toString().endsWith(".class")) Files.copy(path, dest);
                }
            }
            StringBuilder cp = new StringBuilder(classes.toString());
            for (String entry : System.getProperty("java.class.path").split(File.pathSeparator))
                cp.append(File.pathSeparator).append(Paths.get(entry).toAbsolutePath());
            String java = Paths.get(System.getProperty("java.home"), "bin", "java").toString();
            for (String phase : List.of("write", "fresh", "reload", "switch")) {
                Path working = phase.equals("switch") ? Files.createDirectory(root.resolve("switch")) : root;
                Process p = new ProcessBuilder(java, "-Djava.awt.headless=true", "-cp", cp.toString(),
                        ProfileIsolationTest.class.getName(), phase).directory(working.toFile()).inheritIO().start();
                if (!p.waitFor(15, TimeUnit.SECONDS)) {
                    p.destroyForcibly();
                    throw new AssertionError("Timed out: " + phase);
                }
                check(p.exitValue() == 0, "profile process " + phase);
            }
            for (String name : List.of("shop-owned", "equipment", "player-profile", "scores"))
                check(!Files.exists(root.resolve(name)), "no shared save: " + name);
            System.out.println("ProfileIsolationTest passed: four processes (including same-JVM profile switching) and " + checks + " parent checks");
        } finally {
            try (Stream<Path> paths = Files.walk(root)) {
                for (Path path : (Iterable<Path>) paths.sorted(Comparator.reverseOrder())::iterator)
                    Files.deleteIfExists(path);
            }
        }
    }
}

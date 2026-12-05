package engine;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import shop.Currency;
import shop.ShopCatalog;
import shop.ShopItem;
import static org.junit.jupiter.api.Assertions.*;

/**
 * GOG-184: an interrupted shop purchase must not leave the player charged
 * without receiving the purchased item.
 *
 * The test simulates the game stopping immediately after the currency
 * deduction has been persisted but before the purchased item is saved.
 */
final class ShopPurchaseCrashRegressionTest {
    private static final int START = 500;

    @TempDir
    Path temp;

    private String oldSave;

    @BeforeEach
    void setUp() throws Exception {
        oldSave = System.getProperty("game.saveDirectory");
        System.setProperty("game.saveDirectory", temp.toString());
        Files.write(temp.resolve("coins"),
                (START + "\n").getBytes(StandardCharsets.UTF_8));
        Files.write(temp.resolve("diamonds"),
                (START + "\n").getBytes(StandardCharsets.UTF_8));
        restartGame();
    }

    @AfterEach
    void tearDown() {
        PurchaseManager.afterPaymentForTests = null;
        if (oldSave == null)
            System.clearProperty("game.saveDirectory");
        else
            System.setProperty("game.saveDirectory", oldSave);
        restartGame();
    }

    /** Forgets the cached managers, like closing and reopening the game. */
    private static void restartGame() {
        FileManager.resetInstanceForTests();
        DiamondManager.resetInstanceForTests();
        CurrencyManager.clearProfileCache();
        PurchaseManager.clearProfileCache();
    }

    /** First affordable item currently on sale for the requested currency. */
    private static ShopItem affordableItem(Currency currency) {
        for (ShopItem item : ShopCatalog.getAll()) {
            if (item.accepts(currency)
                    && ShopCatalog.isOnSale(item, LocalDate.now())
                    && !PurchaseManager.getInstance().isOwned(item)) {
                int price = PurchaseManager.getInstance()
                        .getPrice(item, currency);
                if (price > 0 && price <= START)
                    return item;
            }
        }
        fail("No affordable " + currency + " shop item is on sale today");
        return null;
    }

    /** Writes a valid existing ownership save before leaving a bad journal. */
    private ShopItem writeExistingOwnership() throws Exception {
        ShopItem item = ShopCatalog.getAll().get(0);
        String contents = "owned." + item.getId() + "=1\n"
                + "selected.ship=STANDARD\n"
                + "selected.skin=CLASSIC\n"
                + "upgrades.migrated=true\n";
        Files.write(temp.resolve("shop-owned"),
                contents.getBytes(StandardCharsets.UTF_8));
        return item;
    }

    @Test
    void emptyPendingJournalDoesNotEraseExistingShopOwnership() throws Exception {
        ShopItem item = writeExistingOwnership();
        byte[] originalOwnership = Files.readAllBytes(temp.resolve("shop-owned"));
        Files.write(temp.resolve("pending-shop-purchase.properties"),
                new byte[0]);

        restartGame();
        PurchaseManager manager = PurchaseManager.getInstance();

        assertTrue(manager.isOwned(item),
                "Existing shop ownership must still load while recovery is blocked");
        assertArrayEquals(originalOwnership,
                Files.readAllBytes(temp.resolve("shop-owned")),
                "A corrupt journal must not overwrite the existing ownership file");
        assertEquals(PurchaseManager.PurchaseResult.SAVE_FAILED,
                manager.purchase(item, Currency.COINS),
                "Purchases must remain blocked until the invalid journal is resolved");
    }

    @Test
    void invalidBalanceInPendingJournalDoesNotEraseExistingShopOwnership()
            throws Exception {
        ShopItem item = writeExistingOwnership();
        byte[] originalOwnership = Files.readAllBytes(temp.resolve("shop-owned"));
        String corruptJournal = "currencyFile=coins\noriginalBalance=abc\n"
                + "shopFileExists=true\nshopOwned.owned." + item.getId()
                + "=1\n";
        Files.write(temp.resolve("pending-shop-purchase.properties"),
                corruptJournal.getBytes(StandardCharsets.UTF_8));

        restartGame();
        PurchaseManager manager = PurchaseManager.getInstance();

        assertTrue(manager.isOwned(item),
                "Existing shop ownership must survive an invalid journal balance");
        assertArrayEquals(originalOwnership,
                Files.readAllBytes(temp.resolve("shop-owned")),
                "A journal with an invalid balance must not overwrite shop ownership");
        assertEquals(PurchaseManager.PurchaseResult.SAVE_FAILED,
                manager.purchase(item, Currency.COINS),
                "Purchases must remain blocked until recovery can complete");
    }

    @Test
    void interruptedCoinPurchaseDoesNotLeavePlayerCharged() {
        ShopItem item = affordableItem(Currency.COINS);
        int originalBalance = CurrencyManager.getInstance().getCoins();

        PurchaseManager.afterPaymentForTests = () -> {
            throw new SimulatedGameStop();
        };

        assertThrows(SimulatedGameStop.class,
                () -> PurchaseManager.getInstance().purchase(item, Currency.COINS),
                "The simulated stop happens after the payment is saved");

        // Simulate closing and relaunching the game.
        PurchaseManager.afterPaymentForTests = null;
        restartGame();

        assertEquals(originalBalance, CurrencyManager.getInstance().getCoins(),
                "An interrupted purchase must restore the original balance");
        assertFalse(PurchaseManager.getInstance().isOwned(item),
                "The interrupted purchase must not grant the item");
    }


    @Test
    void interruptedDiamondPurchaseRestoresOriginalBalanceAndOwnership() {
        ShopItem item = affordableItem(Currency.DIAMONDS);
        int originalBalance = DiamondManager.getInstance().getDiamonds();

        PurchaseManager.afterPaymentForTests = () -> {
            throw new SimulatedGameStop();
        };

        assertThrows(SimulatedGameStop.class,
                () -> PurchaseManager.getInstance().purchase(item, Currency.DIAMONDS),
                "The simulated stop happens after the diamond payment is saved");

        PurchaseManager.afterPaymentForTests = null;
        restartGame();

        assertEquals(originalBalance, DiamondManager.getInstance().getDiamonds(),
                "An interrupted purchase must restore the original diamond balance");
        assertFalse(PurchaseManager.getInstance().isOwned(item),
                "The interrupted diamond purchase must not grant the item");
    }

    @Test
    void successfulCoinPurchasePersistsBalanceAndOwnership() {
        ShopItem item = affordableItem(Currency.COINS);
        int originalBalance = CurrencyManager.getInstance().getCoins();
        int price = PurchaseManager.getInstance().getPrice(item, Currency.COINS);

        assertEquals(PurchaseManager.PurchaseResult.SUCCESS,
                PurchaseManager.getInstance().purchase(item, Currency.COINS));

        restartGame();
        assertEquals(originalBalance - price, CurrencyManager.getInstance().getCoins());
        assertTrue(PurchaseManager.getInstance().isOwned(item));
        assertFalse(Files.exists(temp.resolve("pending-shop-purchase.properties")),
                "A committed purchase leaves no rollback journal");
    }

    @Test
    void successfulDiamondPurchasePersistsBalanceAndOwnership() {
        ShopItem item = affordableItem(Currency.DIAMONDS);
        int originalBalance = DiamondManager.getInstance().getDiamonds();
        int price = PurchaseManager.getInstance().getPrice(item, Currency.DIAMONDS);

        assertEquals(PurchaseManager.PurchaseResult.SUCCESS,
                PurchaseManager.getInstance().purchase(item, Currency.DIAMONDS));

        restartGame();
        assertEquals(originalBalance - price, DiamondManager.getInstance().getDiamonds());
        assertTrue(PurchaseManager.getInstance().isOwned(item));
        assertFalse(Files.exists(temp.resolve("pending-shop-purchase.properties")),
                "A committed purchase leaves no rollback journal");
    }

    private static final class SimulatedGameStop extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}

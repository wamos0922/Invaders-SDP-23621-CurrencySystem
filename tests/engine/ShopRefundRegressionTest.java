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
 * GOG-183: when a purchase was paid but the item could not be saved, the
 * shop refunded the price without checking that the refund was saved. If
 * the wallet could not be saved either, the refund was lost: after a
 * restart the player had paid and owned nothing.
 *
 * The disk "breaks" right after the payment is saved: a folder is put
 * where the shop save and the wallet save write their temporary files.
 * Every test uses a temp save folder, never the player's real save.
 */
final class ShopRefundRegressionTest {
    private static final int START = 500;

    @TempDir Path temp;
    private String oldSave;

    @BeforeEach void setUp() throws Exception {
        oldSave = System.getProperty("game.saveDirectory");
        System.setProperty("game.saveDirectory", temp.toString());
        write("coins", START);
        write("diamonds", START);
        restartGame();
    }

    @AfterEach void tearDown() {
        PurchaseManager.afterPaymentForTests = null;
        if (oldSave == null) System.clearProperty("game.saveDirectory");
        else System.setProperty("game.saveDirectory", oldSave);
        restartGame();
    }

    /** Forgets every cached manager, like closing and opening the game. */
    private static void restartGame() {
        FileManager.resetInstanceForTests();
        DiamondManager.resetInstanceForTests();
        CurrencyManager.clearProfileCache();
        PurchaseManager.clearProfileCache();
    }

    private void write(String file, int balance) throws Exception {
        Files.write(temp.resolve(file), (balance + "\n").getBytes(StandardCharsets.UTF_8));
    }

    /** First item on sale today that can be bought with this currency. */
    private static ShopItem itemFor(Currency currency) {
        for (ShopItem item : ShopCatalog.getAll()) {
            if (item.accepts(currency) && ShopCatalog.isOnSale(item, LocalDate.now())
                    && !PurchaseManager.getInstance().isOwned(item)) {
                int price = PurchaseManager.getInstance().getPrice(item, currency);
                if (price > 0 && price <= START)
                    return item;
            }
        }
        fail("No affordable " + currency + " item on sale");
        return null;
    }

    /** After the payment is saved, the shop save and this wallet save fail. */
    private void breakDiskAfterPayment(String walletFile) {
        PurchaseManager.afterPaymentForTests = () -> {
            try {
                Files.createDirectory(temp.resolve("shop-owned.tmp"));
                Files.createDirectory(temp.resolve(walletFile + ".tmp"));
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        };
    }

    private void fixDisk(String walletFile) throws Exception {
        PurchaseManager.afterPaymentForTests = null;
        Files.deleteIfExists(temp.resolve("shop-owned.tmp"));
        Files.deleteIfExists(temp.resolve(walletFile + ".tmp"));
    }

    @Test void coinRefundIsNotLostWhenTheWalletCannotBeSaved() throws Exception {
        ShopItem item = itemFor(Currency.COINS);
        breakDiskAfterPayment("coins");

        assertEquals(PurchaseManager.PurchaseResult.SAVE_FAILED,
                PurchaseManager.getInstance().purchase(item, Currency.COINS));
        assertFalse(PurchaseManager.getInstance().isOwned(item), "The item isn't granted");

        fixDisk("coins");
        restartGame();
        assertFalse(PurchaseManager.getInstance().isOwned(item),
                "The item isn't owned after a restart");
        assertEquals(START, CurrencyManager.getInstance().getCoins(),
                "The coins come back after a restart");
    }

    @Test void coinRefundIsPaidOnlyOnce() throws Exception {
        ShopItem item = itemFor(Currency.COINS);
        breakDiskAfterPayment("coins");
        PurchaseManager.getInstance().purchase(item, Currency.COINS);
        fixDisk("coins");

        restartGame();
        CurrencyManager.getInstance().getCoins();
        restartGame();
        assertEquals(START, CurrencyManager.getInstance().getCoins(),
                "A second restart doesn't pay the refund again");
        assertFalse(Files.exists(temp.resolve("pending-coin-refunds.properties")),
                "Nothing is left owed once the refund is paid");
    }

    @Test void diamondRefundIsNotLostWhenTheWalletCannotBeSaved() throws Exception {
        ShopItem item = itemFor(Currency.DIAMONDS);
        breakDiskAfterPayment("diamonds");

        assertEquals(PurchaseManager.PurchaseResult.SAVE_FAILED,
                PurchaseManager.getInstance().purchase(item, Currency.DIAMONDS));
        assertFalse(PurchaseManager.getInstance().isOwned(item), "The item isn't granted");

        fixDisk("diamonds");
        restartGame();
        assertFalse(PurchaseManager.getInstance().isOwned(item),
                "The item isn't owned after a restart");
        assertEquals(START, DiamondManager.getInstance().getDiamonds(),
                "The diamonds come back after a restart");
        restartGame();
        assertEquals(START, DiamondManager.getInstance().getDiamonds(),
                "A second restart doesn't pay the refund again");
    }

    @Test void refundStillWorksWhenOnlyTheShopSaveFails() throws Exception {
        ShopItem item = itemFor(Currency.COINS);
        PurchaseManager.afterPaymentForTests = () -> {
            try {
                Files.createDirectory(temp.resolve("shop-owned.tmp"));
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        };
        assertEquals(PurchaseManager.PurchaseResult.SAVE_FAILED,
                PurchaseManager.getInstance().purchase(item, Currency.COINS));
        assertEquals(START, CurrencyManager.getInstance().getCoins(),
                "Refunded right away");
        fixDisk("coins");
        restartGame();
        assertEquals(START, CurrencyManager.getInstance().getCoins());
    }
}

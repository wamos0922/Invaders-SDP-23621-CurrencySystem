package engine;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import shop.Currency;
import shop.ShopCatalog;
import shop.ShopItem;
import static org.junit.jupiter.api.Assertions.*;

/**
 * GOG-176: a coin purchase could succeed even when the new coin balance
 * failed to save. After a restart the item was owned but the coins were
 * back. A purchase must now succeed only when the deduction is saved.
 *
 * A save failure is simulated by putting a folder where the coin save
 * writes its temporary file, so only the coin save fails; the shop's own
 * save still works, exactly as in the bug report.
 *
 * Review follow-up: restarting a level takes back that attempt's coins with
 * CurrencyManager.reclaim(), which works even when the coin save fails.
 */
final class ShopCoinSaveRegressionTest {
    private static final String SKIN_ID = "skin_crimson_hull";
    private static final int START_COINS = 100;

    @TempDir Path temp;
    private String oldSave;
    private ShopItem skin;
    private int price;

    @BeforeEach void setUp() {
        oldSave = System.getProperty("game.saveDirectory");
        System.setProperty("game.saveDirectory", temp.toString());
        reload();
        CurrencyManager.getInstance().addCoins(START_COINS);
        skin = ShopCatalog.findById(SKIN_ID);
        assertNotNull(skin, "The test skin exists in the catalog");
        price = PurchaseManager.getInstance().getPrice(skin, Currency.COINS);
        assertTrue(price > 0 && price <= START_COINS, "The test skin is affordable");
    }

    @AfterEach void tearDown() {
        if (oldSave == null) System.clearProperty("game.saveDirectory");
        else System.setProperty("game.saveDirectory", oldSave);
        reload();
    }

    /** Forgets the cached managers, like restarting the game. */
    private static void reload() {
        CurrencyManager.clearProfileCache();
        DiamondManager.clearProfileCache();
        PurchaseManager.clearProfileCache();
    }

    /** Makes the next coin save fail: the temporary file can't be created. */
    private void breakCoinSave() throws Exception {
        Files.createDirectory(temp.resolve("coins.tmp"));
    }

    private void fixCoinSave() throws Exception {
        Files.delete(temp.resolve("coins.tmp"));
    }

    private static int savedCoins() {
        return FileManager.getInstance().loadCoins();
    }

    @Test void successfulCoinPurchaseIsSavedAfterRestart() {
        assertEquals(PurchaseManager.PurchaseResult.SUCCESS,
                PurchaseManager.getInstance().purchase(skin, Currency.COINS));
        assertEquals(START_COINS - price, CurrencyManager.getInstance().getCoins());

        reload();
        assertEquals(START_COINS - price, CurrencyManager.getInstance().getCoins(),
                "The deduction survives a restart");
        assertTrue(PurchaseManager.getInstance().isOwned(skin),
                "The skin is still owned after a restart");
    }

    @Test void trySpendFailsWhenTheBalanceCannotBeSaved() throws Exception {
        breakCoinSave();

        assertFalse(CurrencyManager.getInstance().trySpend(price),
                "Spending reports failure when the new balance isn't saved");
        assertEquals(START_COINS, CurrencyManager.getInstance().getCoins(),
                "The balance in memory is unchanged");
        assertEquals(START_COINS, savedCoins(), "The saved balance is unchanged");
    }

    @Test void purchaseFailsWhenTheCoinDeductionCannotBeSaved() throws Exception {
        breakCoinSave();

        assertEquals(PurchaseManager.PurchaseResult.SAVE_FAILED,
                PurchaseManager.getInstance().purchase(skin, Currency.COINS),
                "The purchase fails instead of succeeding");
        assertFalse(PurchaseManager.getInstance().isOwned(skin), "The skin isn't granted");
        assertEquals(START_COINS, CurrencyManager.getInstance().getCoins(),
                "Nothing was charged");
    }

    @Test void failedPurchaseLeavesNothingBehindAfterRestart() throws Exception {
        breakCoinSave();
        PurchaseManager.getInstance().purchase(skin, Currency.COINS);
        fixCoinSave();

        reload();
        assertFalse(PurchaseManager.getInstance().isOwned(skin),
                "The skin isn't owned after a restart");
        assertEquals(START_COINS, CurrencyManager.getInstance().getCoins(),
                "The original balance is kept after a restart");
    }

    @Test void purchaseWorksAgainOnceSavingWorks() throws Exception {
        breakCoinSave();
        PurchaseManager.getInstance().purchase(skin, Currency.COINS);
        fixCoinSave();

        assertEquals(PurchaseManager.PurchaseResult.SUCCESS,
                PurchaseManager.getInstance().purchase(skin, Currency.COINS));
        reload();
        assertTrue(PurchaseManager.getInstance().isOwned(skin));
        assertEquals(START_COINS - price, CurrencyManager.getInstance().getCoins());
    }

    @Test void reclaimLowersTheBalanceEvenWhenTheSaveFails() throws Exception {
        breakCoinSave();
        CurrencyManager.getInstance().reclaim(30);
        assertEquals(START_COINS - 30, CurrencyManager.getInstance().getCoins(),
                "A restarted level's coins are taken back even if saving fails");
    }

    @Test void reclaimIsSavedAndNeverGoesBelowZero() {
        CurrencyManager.getInstance().reclaim(30);
        reload();
        assertEquals(START_COINS - 30, CurrencyManager.getInstance().getCoins(),
                "The reclaimed coins stay taken back after a restart");
        CurrencyManager.getInstance().reclaim(START_COINS);
        assertEquals(0, CurrencyManager.getInstance().getCoins(), "The balance stops at zero");
    }

    @Test void failedOwnershipSaveRefundsTheCoins() throws Exception {
        Files.createDirectory(temp.resolve("shop-owned.tmp"));

        assertEquals(PurchaseManager.PurchaseResult.SAVE_FAILED,
                PurchaseManager.getInstance().purchase(skin, Currency.COINS));
        assertFalse(PurchaseManager.getInstance().isOwned(skin), "The skin isn't granted");
        assertEquals(START_COINS, CurrencyManager.getInstance().getCoins(), "The coins are refunded");

        Files.delete(temp.resolve("shop-owned.tmp"));
        reload();
        assertFalse(PurchaseManager.getInstance().isOwned(skin), "Still not owned after a restart");
        assertEquals(START_COINS, CurrencyManager.getInstance().getCoins(),
                "The refund was saved");
    }

    @Test void insufficientFundsChangesNothing() {
        ShopItem expensive = null;
        for (ShopItem item : ShopCatalog.getAll())
            if (item.accepts(Currency.COINS)
                    && PurchaseManager.getInstance().getPrice(item, Currency.COINS) > START_COINS) {
                expensive = item;
                break;
            }
        assertNotNull(expensive, "The catalog has something that costs more than the balance");

        assertEquals(PurchaseManager.PurchaseResult.INSUFFICIENT_FUNDS,
                PurchaseManager.getInstance().purchase(expensive, Currency.COINS));
        assertFalse(PurchaseManager.getInstance().isOwned(expensive));
        assertEquals(START_COINS, CurrencyManager.getInstance().getCoins());
        assertEquals(START_COINS, savedCoins());
    }

    @Test void diamondPurchaseIsUnaffected() throws Exception {
        int diamondPrice = PurchaseManager.getInstance().getPrice(skin, Currency.DIAMONDS);
        DiamondManager.getInstance().addDiamonds(diamondPrice);
        breakCoinSave(); // a broken coin save must not block diamond purchases

        assertEquals(PurchaseManager.PurchaseResult.SUCCESS,
                PurchaseManager.getInstance().purchase(skin, Currency.DIAMONDS));
        assertEquals(START_COINS, CurrencyManager.getInstance().getCoins(),
                "Paying with diamonds doesn't touch coins");
        reload();
        assertTrue(PurchaseManager.getInstance().isOwned(skin));
        assertEquals(0, DiamondManager.getInstance().getDiamonds());
    }

    @Test void profilesKeepSeparateBalances() throws Exception {
        PurchaseManager.getInstance().purchase(skin, Currency.COINS);
        File other = Files.createDirectory(temp.resolve("other-profile")).toFile();
        System.setProperty("game.saveDirectory", other.getAbsolutePath());
        reload();

        assertEquals(0, CurrencyManager.getInstance().getCoins(),
                "Another profile doesn't see this profile's coins");
        assertFalse(PurchaseManager.getInstance().isOwned(skin),
                "Another profile doesn't own this profile's skin");
    }
}

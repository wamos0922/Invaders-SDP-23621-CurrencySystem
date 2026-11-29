package endless;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Standalone regression checks for GOG-9 card definitions and run state. */
public final class EndlessCardManagerTest {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        check(EndlessCardManager.getAllCards().size() == 10, "catalog must contain 10 cards");
        int offensive = 0;
        int defensive = 0;
        for (EndlessCard card : EndlessCardManager.getAllCards()) {
            check(card.getMaxLevel() == 3, card.getId() + " must have 3 levels");
            if (card.getCategory() == EndlessCard.Category.OFFENSIVE) offensive++;
            else defensive++;
            check(card.getLevelValue(1) > 0 && card.getLevelValue(2) > 0 && card.getLevelValue(3) > 0,
                    card.getId() + " must define values for all levels");
        }
        check(offensive == 5 && defensive == 5, "catalog must contain five cards per category");
        check(EndlessCardManager.getCard("not_a_card") == null, "unknown definition lookup should return null");

        EndlessCardManager manager = new EndlessCardManager(new Random(17));
        List<EndlessCard> choices = manager.generateChoices();
        check(choices.size() == 3, "initial offer must contain three cards");
        Set<String> unique = new HashSet<String>();
        for (EndlessCard card : choices) unique.add(card.getId());
        check(unique.size() == 3, "choices must be distinct");
        String first = choices.get(0).getId();
        check(manager.selectCard(first), "offered card should be selectable");
        check(manager.getLevel(first) == 1, "first acquisition must set level 1");
        check(!manager.selectCard(first), "same offer must not be selectable twice");

        choices = manager.generateChoices();
        String upgrade = findId(choices, first);
        while (upgrade == null) {
            choices = manager.generateChoices();
            upgrade = findId(choices, first);
        }
        check(manager.selectCard(first), "owned card below level 3 should be upgradeable");
        check(manager.getLevel(first) == 2, "first upgrade must set level 2");
        choices = manager.generateChoices();
        while (findId(choices, first) == null) choices = manager.generateChoices();
        check(manager.selectCard(first), "level 2 card should be upgradeable to level 3");
        check(manager.getLevel(first) == 3, "second upgrade must set level 3");
        check(!manager.isEligible(first), "level 3 card must leave the pool");
        check(!manager.getEligibleCards().contains(EndlessCardManager.getCard(first)), "level 3 card must not be offered");

        // Both barrier choices exclude the other immediately, while remaining upgradeable.
        manager.reset();
        manager.generateChoices();
        forceOfferAndSelect(manager, EndlessCardManager.EMERGENCY_BARRIER);
        check(manager.getLevel(EndlessCardManager.EMERGENCY_BARRIER) == 1, "emergency barrier acquired");
        check(!manager.isEligible(EndlessCardManager.DEFLECT_BARRIER), "deflect barrier excluded after emergency barrier");
        check(manager.isEligible(EndlessCardManager.EMERGENCY_BARRIER), "selected barrier remains upgradeable");
        manager.reset();
        forceOfferAndSelect(manager, EndlessCardManager.DEFLECT_BARRIER);
        check(manager.getLevel(EndlessCardManager.DEFLECT_BARRIER) == 1, "deflect barrier acquired");
        check(!manager.isEligible(EndlessCardManager.EMERGENCY_BARRIER), "emergency barrier excluded after deflect barrier");

        manager.reset();
        check(!manager.hasBarrier(), "reset must clear barrier lockout");
        check(manager.getLevel(EndlessCardManager.DEFLECT_BARRIER) == 0, "reset must clear card ownership");
        check(manager.getEligibleCards().size() == 10, "reset must restore all cards to the pool");
        check(!manager.selectCard(EndlessCardManager.RAPID_FIRE), "reset must clear pending choices");

        // When fewer than three cards remain, offer all remaining eligible cards.
        manager.reset();
        int safety = 0;
        while (manager.getEligibleCards().size() > 2 && safety++ < 100) {
            List<EndlessCard> offer = manager.generateChoices();
            check(offer.size() == 3, "three choices should be offered while at least three are eligible");
            check(manager.selectCard(offer.get(0).getId()), "offered card should be selectable while exhausting the pool");
        }
        check(manager.getEligibleCards().size() <= 2, "test should exhaust the pool to fewer than three eligible cards");
        List<EndlessCard> shortOffer = manager.generateChoices();
        check(shortOffer.size() == manager.getEligibleCards().size(), "short pool should return all remaining eligible cards");
        Set<String> shortUnique = new HashSet<String>();
        for (EndlessCard card : shortOffer) shortUnique.add(card.getId());
        check(shortUnique.size() == shortOffer.size(), "short offer must remain distinct");

        System.out.println("EndlessCardManagerTest: " + checks + " checks passed");
    }

    private static String findId(List<EndlessCard> cards, String id) {
        for (EndlessCard card : cards) if (card.getId().equals(id)) return id;
        return null;
    }

    private static void forceOfferAndSelect(EndlessCardManager manager, String cardId) {
        for (int attempt = 0; attempt < 1000; attempt++) {
            List<EndlessCard> offer = manager.generateChoices();
            if (findId(offer, cardId) != null) {
                check(manager.selectCard(cardId), cardId + " should be selectable from its offer");
                return;
            }
        }
        throw new AssertionError("could not generate an offer containing " + cardId);
    }
}

package org.Azkerash.riftfall.construction;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.nbt.CompoundTag;

import org.junit.jupiter.api.Test;

class ContributionPaymentsTest {
    @Test
    void playersReceiveNinetyPercentOfTheSameEmployeeValuation() {
        for (long value : new long[] {10, 100, 1000, 10000})
            assertEquals(
                    Math.round(ContributionPayments.employeeTotal(value) * .9),
                    ContributionPayments.playerTotal(value));
        assertTrue(ContributionPayments.playerTotal(100) < ContributionPayments.playerTotal(1000));
    }

    @Test
    void splittingFormsDoesNotMultiplyTheCumulativePayment() {
        long total = 0, previous = 0;
        for (long next : new long[] {10, 11, 12, 100, 500, 1000}) {
            var receipt = new CompoundTag();
            receipt.putLong("FromEffort", previous);
            receipt.putLong("ToEffort", next);
            total += ContributionPayments.reward(receipt, 0, 0).coins();
            previous = next;
        }
        assertEquals(ContributionPayments.playerTotal(1000), total);
    }

    @Test
    void noContributionAndRepeatedBookingsHaveNoGoldReward() {
        assertEquals(0, ContributionPayments.playerTotal(0));
        var receipt = new CompoundTag();
        receipt.putLong("FromEffort", 100);
        receipt.putLong("ToEffort", 100);
        assertEquals(0, ContributionPayments.reward(receipt, 100, 100).coins());
    }
}

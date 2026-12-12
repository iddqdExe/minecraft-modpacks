package com.aetherteam.aetherii.inventory;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CurrencyTransferTest {
    @Test
    void rightClickHalvesTheWholeBalanceBeforeApplyingTheStackLimit() {
        assertEquals(0, CurrencyTransfer.withdraw(1, 1));
        assertEquals(1, CurrencyTransfer.withdraw(3, 1));
        assertEquals(64, CurrencyTransfer.withdraw(100, 0));
        assertEquals(50, CurrencyTransfer.withdraw(100, 1));
        assertEquals(63, CurrencyTransfer.withdraw(127, 1));
        assertEquals(64, CurrencyTransfer.withdraw(128, 1));
        assertEquals(64, CurrencyTransfer.withdraw(129, 1));
        assertEquals(64, CurrencyTransfer.withdraw(Integer.MAX_VALUE, 1));
    }

    @Test
    void onlyWholeCoinsThatFitAreAccepted() {
        assertEquals(64, CurrencyTransfer.deposit(100, 64, 10, 0));
        assertEquals(1, CurrencyTransfer.deposit(100, 64, 10, 1));
        assertEquals(0, CurrencyTransfer.deposit(Integer.MAX_VALUE - 9, 64, 10, 0));
        assertEquals(0, CurrencyTransfer.deposit(Integer.MAX_VALUE - 9, 64, 10, 1));
        assertEquals(2, CurrencyTransfer.deposit(Integer.MAX_VALUE - 20, 64, 10, 0));
        assertEquals(1, CurrencyTransfer.deposit(Integer.MAX_VALUE - 20, 64, 10, 1));
    }

    @Test
    void invalidClicksAndEmptyStacksDoNotTransferCurrency() {
        for (int button : new int[]{-1, 2, Integer.MAX_VALUE}) {
            assertEquals(0, CurrencyTransfer.withdraw(10, button));
            assertEquals(0, CurrencyTransfer.deposit(10, 32, 1, button));
        }
        for (int invalid : new int[]{Integer.MIN_VALUE, -1, 0}) {
            assertEquals(0, CurrencyTransfer.withdraw(invalid, 0));
            assertEquals(0, CurrencyTransfer.deposit(0, invalid, 1, 0));
            assertEquals(0, CurrencyTransfer.deposit(0, 64, invalid, 1));
        }
        assertEquals(0, CurrencyTransfer.deposit(-1, 64, 1, 1));
    }

    @Test
    void transfersCannotExceedTheBalanceOrOverflowIt() {
        for (int balance : new int[]{0, 1, 63, 64, 65, 127, 128, Integer.MAX_VALUE - 1, Integer.MAX_VALUE}) {
            for (int button : new int[]{0, 1}) {
                int taken = CurrencyTransfer.withdraw(balance, button);
                assertTrue(taken >= 0 && taken <= Math.min(balance, 64));
                assertEquals(taken, CurrencyTransfer.deposit(balance - taken, taken, 1, 0));
                for (int value : new int[]{1, 10, 100, Integer.MAX_VALUE}) {
                    int accepted = CurrencyTransfer.deposit(balance, 64, value, button);
                    assertTrue(accepted >= 0 && accepted <= (button == 0 ? 64 : 1));
                    assertTrue(balance + (long) accepted * value <= Integer.MAX_VALUE);
                }
            }
        }
    }
}

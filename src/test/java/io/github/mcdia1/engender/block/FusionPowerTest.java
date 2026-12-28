package io.github.mcdia1.engender.block;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class FusionPowerTest {
    @Test void simulationIsReadOnlyAndInputsShareOneBudget() {
        FusionPower power = new FusionPower();
        assertEquals(0, power.receive(Long.MIN_VALUE, false, 1));
        assertEquals(0, power.receive(0, false, 1));
        assertEquals(8192, power.receive(Long.MAX_VALUE, true, 1));
        assertEquals(0, power.stored());
        assertEquals(1000, power.receive(1000, false, 1));
        assertEquals(7192, power.receive(Long.MAX_VALUE, true, 1));
        assertEquals(7192, power.receive(Long.MAX_VALUE, false, 1));
        assertEquals(0, power.receive(1, false, 1));
        assertEquals(8192, power.receive(Long.MAX_VALUE, false, 2));
        assertEquals(16384, power.stored());
    }

    @Test void fullBufferAndReloadAreBounded() {
        FusionPower power = new FusionPower();
        power.load(Integer.MIN_VALUE);
        assertEquals(0, power.stored());
        power.load(Integer.MAX_VALUE);
        assertEquals(0, power.receive(Long.MAX_VALUE, false, 0));
        assertEquals(2, power.advance(2, 256));
        assertEquals(256, power.receive(Long.MAX_VALUE, true, 0));
        FusionPower restored = new FusionPower();
        restored.load(power.stored());
        assertEquals(256, restored.receive(Long.MAX_VALUE, false, 1));
        assertEquals(FusionPower.CAPACITY, restored.stored());
    }

    @Test void onlyAnExtraTickCostsPower() {
        FusionPower power = new FusionPower();
        power.load(256);
        assertEquals(1, power.advance(1, 256));
        assertEquals(1, power.advance(10, 257));
        assertEquals(1, power.advance(10, 0));
        assertEquals(256, power.stored());
        assertEquals(2, power.advance(10, 256));
        assertEquals(1, power.advance(8, 256));
        assertEquals(0, power.stored());
    }
}

package studio.stillwater.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class FieldTest {
    @Test public void classifiesConservatively() {
        assertEquals(Field.WATER,Field.material(0x305478,.8f));
        assertEquals(Field.AIR,Field.material(0x305478,.2f));
        assertEquals(Field.LEAVES,Field.material(0x307940,.6f));
        assertEquals(0,Field.material(0xddbaa1,.7f));
    }
    @Test public void phasesStayContinuousAcrossMinutesAndDays() {
        for(int k:new int[]{1,2,4}) for(double t:new double[]{0,59.999,3599.99,86400.0,2000000.0}) {
            assertTrue(Math.abs(Field.wave(k,t,.4,.7))<=1);
            assertTrue(Math.abs(Field.wave(k,t,.4,.7)-Field.wave(k,t+.001,.4,.7))<.002);
        }
    }
    @Test public void unclassifiedVerticesStayStill() {
        assertEquals(0,Field.wave(0,580,.2,.7),0);
    }
}

package com.spms.model.spot;

import com.spms.exception.InvalidSpotSpecificationException;
import com.spms.model.Driver;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests of the Factory pattern and of the subtype eligibility rules (TC03, TC04, TC14). */
class ParkingSpotFactoryTest {

    private final ParkingSpotFactory factory = new ParkingSpotFactory();

    private static Driver driver(boolean blueBadge, boolean ev) {
        return new Driver("d@test.local", "hash", "Test Driver", "AB12 CDE", blueBadge, ev);
    }

    @Test
    void createsTheSubclassMatchingEachSpotType() {
        assertInstanceOf(StandardParkingSpot.class, factory.create(SpotSpecification.standard("s-1", "L1")));
        assertInstanceOf(EVChargingSpot.class, factory.create(SpotSpecification.ev("EV-1", "L1", ConnectorType.CCS, 50)));
        assertInstanceOf(AccessibleParkingSpot.class,
                factory.create(SpotSpecification.accessible("A-1", "L0", new BigDecimal("3.6"))));
    }

    @Test
    void normalisesTheSpotCodeAndStartsAvailable() {
        ParkingSpot spot = factory.create(SpotSpecification.standard("  l1-007 ", "L1"));
        assertEquals("L1-007", spot.getSpotCode());
        assertEquals(SpotStatus.AVAILABLE, spot.getStatus());
    }

    @Test
    void rejectsAnEvSpotWithoutAConnectorOrWithZeroKilowatts() {
        assertThrows(InvalidSpotSpecificationException.class,
                () -> factory.create(new SpotSpecification(SpotType.EV, "EV-2", null, null, 22, null)));
        assertThrows(InvalidSpotSpecificationException.class,
                () -> factory.create(SpotSpecification.ev("EV-3", null, ConnectorType.TYPE_2, 0)));
    }

    @Test
    void rejectsAnAccessibleBayNarrowerThanTheStandard() {
        assertThrows(InvalidSpotSpecificationException.class,
                () -> factory.create(SpotSpecification.accessible("A-2", null, new BigDecimal("3.59"))));
    }

    @Test
    void rejectsAMissingTypeOrCode() {
        assertThrows(InvalidSpotSpecificationException.class, () -> factory.create(null));
        assertThrows(InvalidSpotSpecificationException.class,
                () -> factory.create(SpotSpecification.standard(" ", null)));
    }

    @Test
    void eachSubtypeAppliesItsOwnEligibilityRule() {
        ParkingSpot standard = factory.create(SpotSpecification.standard("S", null));
        ParkingSpot ev = factory.create(SpotSpecification.ev("E", null, ConnectorType.CCS, 50));
        ParkingSpot accessible = factory.create(SpotSpecification.accessible("A", null, new BigDecimal("3.6")));

        Driver petrol = driver(false, false);
        assertTrue(standard.isEligibleFor(petrol));
        assertFalse(ev.isEligibleFor(petrol));           // EV bays only for electric vehicles
        assertFalse(accessible.isEligibleFor(petrol));   // accessible bays only for Blue Badge holders
        assertTrue(ev.isEligibleFor(driver(false, true)));
        assertTrue(accessible.isEligibleFor(driver(true, false)));
    }

    @Test
    void anOutOfServiceBayCannotBeOccupiedAndReleaseDoesNotReopenIt() {
        ParkingSpot spot = factory.create(SpotSpecification.standard("S", null));
        spot.markOutOfService();
        assertThrows(IllegalStateException.class, spot::markOccupied);
        spot.release();
        assertEquals(SpotStatus.OUT_OF_SERVICE, spot.getStatus());
        spot.returnToService();
        assertEquals(SpotStatus.AVAILABLE, spot.getStatus());
    }
}

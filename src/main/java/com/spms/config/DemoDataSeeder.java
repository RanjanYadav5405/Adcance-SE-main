package com.spms.config;

import com.spms.model.Administrator;
import com.spms.model.Attendant;
import com.spms.model.Driver;
import com.spms.model.ParkingLot;
import com.spms.model.PricingPolicy;
import com.spms.model.spot.ConnectorType;
import com.spms.model.spot.ParkingSpotFactory;
import com.spms.model.spot.SpotSpecification;
import com.spms.model.spot.SpotType;
import com.spms.repository.ParkingLotRepository;
import com.spms.repository.PricingPolicyRepository;
import com.spms.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Seeds a small, <b>hypothetical</b> data set for the demonstration and the integration tests
 * (scenario in Table 1 of the report, scaled down to a few spots per car park).
 * Runs only when the database is empty and {@code spms.demo-data.enabled=true}.
 * The demo accounts are for local testing only and must never be enabled in production.
 */
@Component
@ConditionalOnProperty(name = "spms.demo-data.enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final ParkingLotRepository lots;
    private final PricingPolicyRepository policies;
    private final UserRepository users;
    private final ParkingSpotFactory factory;
    private final PasswordEncoder encoder;
    private final String demoPassword;

    public DemoDataSeeder(ParkingLotRepository lots, PricingPolicyRepository policies, UserRepository users,
                          ParkingSpotFactory factory, PasswordEncoder encoder,
                          @Value("${spms.demo.password}") String demoPassword) {
        this.lots = lots;
        this.policies = policies;
        this.users = users;
        this.factory = factory;
        this.encoder = encoder;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (lots.count() > 0) {
            return;   // never overwrite existing data
        }
        BigDecimal hourly = new BigDecimal("2.40");
        BigDecimal cap = new BigDecimal("15.00");

        // Central Multi-Storey: standard, EV and accessible bays (all three spot types).
        ParkingLot central = new ParkingLot("Central Multi-Storey", "1 Market Street, Northbridge",
                new BigDecimal("52.950000"), new BigDecimal("-1.150000"));
        for (int i = 1; i <= 4; i++) {
            central.addSpot(factory.create(SpotSpecification.standard("L1-00" + i, "Level 1")));
        }
        central.addSpot(factory.create(SpotSpecification.ev("L1-EV1", "Level 1", ConnectorType.TYPE_2, 22)));
        central.addSpot(factory.create(SpotSpecification.ev("L1-EV2", "Level 1", ConnectorType.CCS, 50)));
        central.addSpot(factory.create(SpotSpecification.accessible("L0-A1", "Ground", new BigDecimal("3.60"))));
        lots.save(central);
        policies.save(PricingPolicy.hourly(central, SpotType.STANDARD, hourly, cap));
        policies.save(PricingPolicy.hourly(central, SpotType.ACCESSIBLE, hourly, cap));
        policies.save(PricingPolicy.evPremium(central, hourly, new BigDecimal("1.60")));

        // Riverside: a small hourly car park.
        ParkingLot riverside = new ParkingLot("Riverside", "12 Quay Road, Northbridge", null, null);
        for (int i = 1; i <= 3; i++) {
            riverside.addSpot(factory.create(SpotSpecification.standard("R-00" + i, null)));
        }
        lots.save(riverside);
        policies.save(PricingPolicy.hourly(riverside, SpotType.STANDARD, hourly, cap));

        // Park and Ride: flat rate of GBP 8.00 for up to 12 hours.
        ParkingLot parkAndRide = new ParkingLot("Park and Ride North", "Ring Road Junction 4, Northbridge", null, null);
        for (int i = 1; i <= 3; i++) {
            parkAndRide.addSpot(factory.create(SpotSpecification.standard("PR-00" + i, null)));
        }
        lots.save(parkAndRide);
        policies.save(PricingPolicy.flatRate(parkAndRide, SpotType.STANDARD, new BigDecimal("8.00"), 12));

        // Demo accounts (one per role, plus EV and Blue Badge drivers to show eligibility rules).
        String hash = encoder.encode(demoPassword);
        users.save(new Administrator("admin@spms.test", hash));
        users.save(new Attendant("attendant@spms.test", hash));
        users.save(new Driver("driver@spms.test", hash, "Demo Driver", "NB12ABC", false, false));
        users.save(new Driver("ev.driver@spms.test", hash, "Demo EV Driver", "EV24XYZ", false, true));
        users.save(new Driver("badge.driver@spms.test", hash, "Demo Badge Driver", "BB70DEF", true, false));

        log.info("Demo data loaded: 3 car parks, 13 spots, 5 pricing policies, 5 demo accounts");
    }
}

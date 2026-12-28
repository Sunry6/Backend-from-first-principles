package com.insure.learning.insurance;

import com.insure.learning.insurance.domain.Money;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.Currency;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
class ScaffoldSmokeTest {
    private final ApplicationContext context;
    ScaffoldSmokeTest(@org.springframework.beans.factory.annotation.Autowired ApplicationContext context) {
        this.context = context;
    }
    @Test void contextLoadsWithUtcClock() {
        assertThat(context.getBean(Clock.class).getZone().getId()).isEqualTo("Z");
    }
    @Test void moneyKeepsExactDecimalsAndNormalizesScale() {
        var money = new Money(new BigDecimal("10000.1"), Currency.getInstance("CNY"));
        assertThat(money.amount()).isEqualTo(new BigDecimal("10000.10"));
        assertThat(money.amount().scale()).isEqualTo(2);
        assertThat(money.currency().getCurrencyCode()).isEqualTo("CNY");
        assertThat(new Money(BigDecimal.ZERO, money.currency()).amount()).isEqualTo(new BigDecimal("0.00"));
    }
    @Test void moneyRejectsMissingNegativeAndExcessScale() {
        var cny = Currency.getInstance("CNY");
        assertThatThrownBy(() -> new Money(null, cny)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Money(BigDecimal.ONE, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Money(new BigDecimal("-0.01"), cny)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Money(new BigDecimal("10000.001"), cny)).isInstanceOf(IllegalArgumentException.class);
    }
}

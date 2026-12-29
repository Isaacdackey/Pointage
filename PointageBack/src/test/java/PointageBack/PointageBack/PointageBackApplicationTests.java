package PointageBack.PointageBack;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import sn.pointage.backend.PointageBackApplication;

@SpringBootTest(classes = PointageBackApplication.class)
@Disabled("Test d'integration complet : necessite une base PostgreSQL accessible et les variables DB_*/JWT_SECRET")
class PointageBackApplicationTests {

    @Test
    void contextLoads() {
    }
}

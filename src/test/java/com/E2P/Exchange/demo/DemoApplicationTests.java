package com.E2P.Exchange.demo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import com.E2P.Exchange.backend.E2PExchangeApplication; // <--- Importa tu clase principal real

// Sustituye 'E2PExchangeApplication.class' por el nombre real de tu clase @SpringBootApplication
@SpringBootTest(classes = E2PExchangeApplication.class) // <--- Esta línea conecta la prueba con tu app
class DemoApplicationTests {


	@Test
	void contextLoads() {
	}

}

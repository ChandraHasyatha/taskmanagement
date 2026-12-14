
package com.growfin.taskmanager;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

@SpringBootTest
@ActiveProfiles("test")
class TaskmanagerApplicationTests {

	@Test
	void contextLoads() {
	}

	@Test
	void mainMethodShouldStartApplication() {
		assertDoesNotThrow(() ->
				TaskmanagerApplication.main(
						new String[]{"--server.port=0"}
				)
		);
	}

}


package com.growfin.taskmanager;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

@SpringBootTest(properties = {
		"app.security.jwt-secret=test-only-secret-with-at-least-thirty-two-bytes",
		"app.security.jwt-issuer=taskmanager-test",
		"app.security.jwt-expiration-seconds=900"
})
class TaskmanagerApplicationTests {

	@Test
	void contextLoads() {
	}

	@Test
	void mainMethodShouldStartApplication() {
		System.setProperty("app.security.jwt-secret", "test-only-secret-with-at-least-thirty-two-bytes");
		try {
			assertDoesNotThrow(() -> TaskmanagerApplication.main(new String[]{}));
		} finally {
			System.clearProperty("app.security.jwt-secret");
		}
	}
}

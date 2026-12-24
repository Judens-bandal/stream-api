package com.stream.stream;

import com.stream.stream.info.service.InfoService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = "app.security.jwt-secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
class StreamApplicationTests {

	@Autowired
	private InfoService infoService;

	@Test
	void contextLoads() {
	}

	@Test
	void createInfoRequiresWritePermission() {
		Assertions.assertThrows(
				AccessDeniedException.class,
				() -> infoService.createInfo(null, new MockHttpServletRequest()));
	}
}

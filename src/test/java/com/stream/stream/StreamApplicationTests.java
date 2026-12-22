package com.stream.stream;

import com.stream.stream.service.InfoService;
import com.stream.stream.utils.exception.SecOpsViolationException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class StreamApplicationTests {

	@Autowired
	private InfoService infoService;

	@Test
	void contextLoads() {
	}

	@Test
	void readOnlyServiceBlocksWriteOperations() {
		Assertions.assertThrows(
				SecOpsViolationException.class,
				() -> infoService.createInfo(null));
	}
}

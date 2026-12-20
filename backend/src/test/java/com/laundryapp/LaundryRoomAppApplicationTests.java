package com.laundryapp;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class LaundryRoomAppApplicationTests {

	@Test
	void contextLoads() {
	}

    @Test
    void verifyCiDetectsFailure() {
        throw new AssertionError("Intentional CI failure");
    }

}

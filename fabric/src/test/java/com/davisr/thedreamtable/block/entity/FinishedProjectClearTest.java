package com.davisr.thedreamtable.block.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A finished and recorded project leaves the table by itself, unless something still needs it. */
class FinishedProjectClearTest {
	@Test
	void aRecordedFinishedProjectIsCleared() {
		assertTrue(TableSession.clearsFinished(true, true, false, false, true, false));
		assertTrue(TableSession.clearsFinished(true, true, false, false, false, false), "nothing to hand back, so the owner may be away");
	}

	@Test
	void itStaysWhileItIsStillNeeded() {
		assertFalse(TableSession.clearsFinished(false, true, false, false, true, false), "not finished");
		assertFalse(TableSession.clearsFinished(true, false, false, false, true, false), "not recorded yet");
		assertFalse(TableSession.clearsFinished(true, true, true, false, true, false), "an old save whose record is still being decided");
		assertFalse(TableSession.clearsFinished(true, true, false, true, true, false), "the queue takes the table over");
		assertFalse(TableSession.clearsFinished(true, true, false, false, false, true), "leftover items wait for their owner");
	}
}

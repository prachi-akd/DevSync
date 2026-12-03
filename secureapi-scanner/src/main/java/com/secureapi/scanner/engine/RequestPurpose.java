package com.secureapi.scanner.engine;

public enum RequestPurpose {

	/** Login, identity resolution, collection harvesting. */
	DISCOVERY,

	/** The attack request of a test case. */
	TEST,

	/** Follow-up reads that confirm whether an attack had an effect. */
	VERIFICATION,

	/** Lab infrastructure (reset, ground truth, metadata). Not counted towards scanner efficiency. */
	CONTROL
}

package com.davisr.thedreamtable.farm.capture;

//? if <1.21.11 {
/** Who may capture: operators and the host of a single-player or LAN world. The server decides; the client uses the same rule to show the control. */
public final class CaptureAccess {
	/** The vanilla operator level, like {@code FarmProtection.OPERATOR_LEVEL}. */
	public static final int OPERATOR_LEVEL = 2;

//?} else {
/*/^*
 * Who may capture: operators (game master permission, as {@code FarmProtection} reads it) and the host of a single-player or
 * LAN world. The server decides; the client uses the same rule to show the control.
 ^/
public final class CaptureAccess {
*///?}
	private CaptureAccess() {
	}

	public static boolean allowed(boolean operator, boolean host) {
		return operator || host;
	}
}

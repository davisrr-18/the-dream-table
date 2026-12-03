package com.davisr.thedreamtable;

import net.minecraft.util.Identifier;

/** {@code Identifier.of}, written once: 1.20.1 builds an identifier with its constructor, 1.21 with the factory. */
public final class Ids {
	private Ids() {
	}

	public static Identifier of(String namespace, String path) {
		//? if <1.21 {
		/*return new Identifier(namespace, path);
		*///?} else {
		return Identifier.of(namespace, path);
		//?}
	}
}

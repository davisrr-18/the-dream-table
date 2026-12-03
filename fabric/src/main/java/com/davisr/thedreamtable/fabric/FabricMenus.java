package com.davisr.thedreamtable.fabric;

import com.davisr.thedreamtable.platform.ExtendedMenuProvider;
import com.davisr.thedreamtable.platform.Menus;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
//? if <1.21 {
/*import net.minecraft.network.PacketByteBuf;
import com.davisr.thedreamtable.network.codec.RegistryByteBuf;
import com.davisr.thedreamtable.network.codec.PacketCodec;
*///?} else {
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
//?}
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

//? if <1.21 {
/*import java.util.Map;
*///?} else {
//?}
import java.util.OptionalInt;
//? if <1.21 {
/*import java.util.concurrent.ConcurrentHashMap;
*///?} else {
//?}

//? if <1.21 {
/*/^* Fabric API's extended screen handlers, whose opening data is written with the codec each type was created with. ^/
final class FabricMenus implements Menus {
	private final Map<ScreenHandlerType<?>, PacketCodec<? super RegistryByteBuf, ?>> codecs = new ConcurrentHashMap<>();

*///?} else {
/** Fabric API's extended screen handlers, whose opening data is written with the type's codec. */
final class FabricMenus implements Menus {
//?}
	@Override
	public <T extends ScreenHandler, D> ScreenHandlerType<T> extendedType(Factory<T, D> factory, PacketCodec<? super RegistryByteBuf, D> codec) {
		//? if <1.21 {
		/*ScreenHandlerType<T> type = new ExtendedScreenHandlerType<>((syncId, inventory, buf) -> factory.create(syncId, inventory, codec.decode(new RegistryByteBuf(buf))));
		codecs.put(type, codec);
		return type;
		*///?} else {
		return new ExtendedScreenHandlerType<>(factory::create, codec);
		//?}
	}

	@Override
	public <D> OptionalInt open(ServerPlayerEntity player, ExtendedMenuProvider<D> provider) {
		//? if <1.21 {
		/*// Fabric writes the opening data after it created the menu but without passing it, so the menu is kept to find its type's codec.
		ScreenHandler[] created = new ScreenHandler[1];
		return player.openHandledScreen(new ExtendedScreenHandlerFactory() {
		*///?} else {
		return player.openHandledScreen(new ExtendedScreenHandlerFactory<D>() {
		//?}
			@Override
			//? if <1.21 {
			/*public void writeScreenOpeningData(ServerPlayerEntity opener, PacketByteBuf buf) {
				write(new RegistryByteBuf(buf), created[0], provider.openingData(opener));
			*///?} else {
			public D getScreenOpeningData(ServerPlayerEntity opener) {
				return provider.openingData(opener);
			//?}
			}

			@Override
			public Text getDisplayName() {
				return provider.getDisplayName();
			}

			@Override
			public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity opener) {
				//? if <1.21 {
				/*created[0] = provider.createMenu(syncId, inventory, opener);
				return created[0];
				*///?} else {
				return provider.createMenu(syncId, inventory, opener);
			}

			@Override
			public boolean shouldCloseCurrentScreen() {
				return provider.shouldCloseCurrentScreen();
				//?}
			}
		});
	}
	//? if <1.21 {
/*
	@SuppressWarnings("unchecked")
	private <D> void write(RegistryByteBuf buf, ScreenHandler menu, D data) {
		PacketCodec<? super RegistryByteBuf, D> codec = menu == null ? null : (PacketCodec<? super RegistryByteBuf, D>) codecs.get(menu.getType());
		if (codec == null) {
			throw new IllegalStateException("Menu type was not created through Menus.extendedType: " + (menu == null ? null : menu.getType()));
		}
		codec.encode(buf, data);
	}
	*///?} else {
	//?}
}

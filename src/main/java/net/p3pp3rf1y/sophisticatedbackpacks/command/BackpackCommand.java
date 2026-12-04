package net.p3pp3rf1y.sophisticatedbackpacks.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.synchronization.SingletonArgumentInfo;
import net.minecraft.commands.CommandBuildContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.command.v2.ArgumentTypeRegistry;
import net.minecraft.server.permissions.Permissions;
import net.p3pp3rf1y.sophisticatedbackpacks.SophisticatedBackpacks;

public class BackpackCommand {
	private BackpackCommand() {
	}

	public static void register() {
		ArgumentTypeRegistry.registerArgumentType(SophisticatedBackpacks.getIdentifier("backpack_uuid"), BackpackUUIDArgumentType.class,
				SingletonArgumentInfo.contextFree(BackpackUUIDArgumentType::backpackUuid));
		ArgumentTypeRegistry.registerArgumentType(SophisticatedBackpacks.getIdentifier("player_name"), BackpackPlayerArgumentType.class,
				SingletonArgumentInfo.contextFree(BackpackPlayerArgumentType::playerName));
		ArgumentTypeRegistry.registerArgumentType(SophisticatedBackpacks.getIdentifier("template_name"), BackpackTemplateArgumentType.class,
				SingletonArgumentInfo.contextFree(BackpackTemplateArgumentType::templateName));
		ArgumentTypeRegistry.registerArgumentType(SophisticatedBackpacks.getIdentifier("backpack_item"), BackpackItemArgumentType.class,
				SingletonArgumentInfo.contextAware(BackpackItemArgumentType::item));
		ArgumentTypeRegistry.registerArgumentType(SophisticatedBackpacks.getIdentifier("backpack_upgrade_item"), BackpackUpgradeItemArgumentType.class,
				SingletonArgumentInfo.contextAware(BackpackUpgradeItemArgumentType::item));

		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, environment) -> registerCommands(dispatcher, buildContext));
	}

	private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext buildContext) {
		LiteralCommandNode<CommandSourceStack> mainNode = dispatcher
				.register(Commands.literal("sb").requires(cs -> cs.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)).then(ListCommand.register())
						.then(GiveCommand.register()).then(RemoveNonPlayerCommand.register()).then(TemplateCommand.register(buildContext)));
		dispatcher.register(
				Commands.literal("sophisticatedbackpacks").requires(cs -> cs.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)).redirect(mainNode));
	}
}

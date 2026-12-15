package com.immorrtalz.bordersonxaeromap;

import com.immorrtalz.bordersonxaeromap.client.ClientPayloadHandler;
import com.immorrtalz.bordersonxaeromap.server.ServerPayloadHandler;
import com.mojang.logging.LogUtils;

import org.slf4j.Logger;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(BordersOnXaeroMap.MODID)
public class BordersOnXaeroMap
{
	public static final String MODID = "bordersonxaeromap";
	public static final Logger LOGGER = LogUtils.getLogger();

	public BordersOnXaeroMap(IEventBus modEventBus, Dist dist)
	{
		BordersOnXaeroMapServer.init(modEventBus);
		if (dist.isClient()) BordersOnXaeroMapClient.init(modEventBus);

		// modEventBus.addListener(BordersOnXaeroMap::register);
		modEventBus.addListener(ClientPayloadHandler::register);
		modEventBus.addListener(ServerPayloadHandler::register);
	}

	/* public static void register(final RegisterPayloadHandlersEvent event)
	{
		final PayloadRegistrar registrar = event.registrar("1");

		registrar.playBidirectional(
			S2CErrorEventData.TYPE,
			S2CErrorEventData.STREAM_CODEC,
			new DirectionalPayloadHandler<>(
				ClientPayloadHandler::handleS2CErrorEvent,
				ServerPayloadHandler::handleS2CErrorEvent));
	} */
}
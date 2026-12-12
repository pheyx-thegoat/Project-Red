package projectred.client;

import net.minecraft.client.multiplayer.ClientLevel;

interface Emitter {
	boolean tick(ClientLevel level);
}

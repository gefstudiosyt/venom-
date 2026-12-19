package com.venommod.venom.client;

import com.venommod.venom.network.MessageKeyAction;
import com.venommod.venom.network.PacketHandler;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import org.lwjgl.input.Keyboard;

public class KeyBindings {
    public static final KeyBinding SUIT =
            new KeyBinding("key.venom.suit", Keyboard.KEY_G, "key.categories.venom");
    public static final KeyBinding TENDRIL =
            new KeyBinding("key.venom.tendril", Keyboard.KEY_R, "key.categories.venom");
    public static final KeyBinding SPIKES =
            new KeyBinding("key.venom.spikes", Keyboard.KEY_V, "key.categories.venom");
    public static final KeyBinding BITE =
            new KeyBinding("key.venom.bite", Keyboard.KEY_B, "key.categories.venom");
    public static final KeyBinding MIND =
            new KeyBinding("key.venom.mind_control", Keyboard.KEY_N, "key.categories.venom");
    public static final KeyBinding ASK_BOND =
            new KeyBinding("key.venom.ask_bond", Keyboard.KEY_H, "key.categories.venom");
    public static final KeyBinding SUMMON_SLUG =
            new KeyBinding("key.venom.summon_slug", Keyboard.KEY_J, "key.categories.venom");
    public static final KeyBinding GRAPPLE =
            new KeyBinding("key.venom.grapple", Keyboard.KEY_C, "key.categories.venom");
    public static final KeyBinding FUSE =
            new KeyBinding("key.venom.fuse", Keyboard.KEY_K, "key.categories.venom");
    public static final KeyBinding COMMAND =
            new KeyBinding("key.venom.command", Keyboard.KEY_Y, "key.categories.venom");
    public static final KeyBinding ABILITY_SELECT =
            new KeyBinding("key.venom.ability_select", Keyboard.KEY_Z, "key.categories.venom");
    public static final KeyBinding ABILITY_USE =
            new KeyBinding("key.venom.ability_use", Keyboard.KEY_X, "key.categories.venom");
    public static final KeyBinding MUTATION =
            new KeyBinding("key.venom.mutation", Keyboard.KEY_M, "key.categories.venom");
    public static final KeyBinding CLIMB =
            new KeyBinding("key.venom.climb", Keyboard.KEY_LCONTROL, "key.categories.venom");

    public static void register() {
        ClientRegistry.registerKeyBinding(SUIT);
        ClientRegistry.registerKeyBinding(TENDRIL);
        ClientRegistry.registerKeyBinding(SPIKES);
        ClientRegistry.registerKeyBinding(BITE);
        ClientRegistry.registerKeyBinding(MIND);
        ClientRegistry.registerKeyBinding(ASK_BOND);
        ClientRegistry.registerKeyBinding(SUMMON_SLUG);
        ClientRegistry.registerKeyBinding(CLIMB);
        ClientRegistry.registerKeyBinding(GRAPPLE);
        ClientRegistry.registerKeyBinding(FUSE);
        ClientRegistry.registerKeyBinding(COMMAND);
        ClientRegistry.registerKeyBinding(ABILITY_SELECT);
        ClientRegistry.registerKeyBinding(ABILITY_USE);
        ClientRegistry.registerKeyBinding(MUTATION);
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (SUIT.isPressed()) send(0);
        if (TENDRIL.isPressed()) send(1);
        if (SPIKES.isPressed()) send(2);
        if (BITE.isPressed()) send(3);
        if (MIND.isPressed()) send(4);
        if (ASK_BOND.isPressed()) send(5);
        if (SUMMON_SLUG.isPressed()) send(6);
        if (GRAPPLE.isPressed()) send(7);
        if (FUSE.isPressed()) send(8);
        if (COMMAND.isPressed()) send(9);
        if (ABILITY_SELECT.isPressed()) send(10);
        if (ABILITY_USE.isPressed()) send(11);
        if (MUTATION.isPressed()) send(12);
    }

    private void send(int action) {
        PacketHandler.CHANNEL.sendToServer(new MessageKeyAction(action));
    }
}

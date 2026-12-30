package livetest;

import io.netty.buffer.ByteBuf;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.*;
import net.minecraft.network.protocol.configuration.*;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.protocol.login.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.network.EventLoopGroupHolder;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;

/** A network client without graphics: logs in over TCP and only knows what the server sends it. */
final class Bot {
    final String name;
    final List<String> chat = new CopyOnWriteArrayList<>();
    final List<String> bars = new CopyOnWriteArrayList<>();
    final Map<Integer, ClientboundAddEntityPacket> entities = new ConcurrentHashMap<>();
    final Map<Integer, String> entityData = new ConcurrentHashMap<>();
    final Map<Integer, ItemStack> window = new ConcurrentHashMap<>();
    volatile int windowId;
    volatile int stateId;
    volatile String title;
    volatile boolean playing;
    volatile String kicked;
    volatile int particles;
    volatile ClientboundResourcePackPushPacket pack;
    /** What a text display says, by entity id. */
    final Map<Integer, String> displays = new ConcurrentHashMap<>();
    /** Every text colour the server sent to any bot, by place: a window title, chat, action bar or display. */
    static final Map<String, Set<String>> colours = new ConcurrentHashMap<>();
    private final Connection connection;
    private int sequence;

    Bot(String name, int port) throws Exception {
        this.name = name;
        connection = new Connection(PacketFlow.CLIENTBOUND);
        InetSocketAddress address = new InetSocketAddress("127.0.0.1", port);
        Connection.connect(address, EventLoopGroupHolder.remote(false), connection).syncUninterruptibly();
        // Without its channel the connection only queues packets, and a bot has no client tick that would send them later.
        while (!connection.isConnected()) Thread.sleep(1);
        connection.initiateServerboundPlayConnection(ServerConnectionDetails.plain(address), listener(ClientLoginPacketListener.class));
        connection.send(new ServerboundHelloPacket(name, UUID.nameUUIDFromBytes(name.getBytes())));
    }

    @SuppressWarnings("unchecked")
    private <T> T listener(Class<T> type) {
        InvocationHandler handler = (proxy, method, args) -> switch (method.getName()) {
            case "isAcceptingMessages" -> true;
            case "onDisconnect" -> {
                kicked = ((DisconnectionDetails) args[0]).reason().getString();
                playing = false;
                yield null;
            }
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            case "toString" -> "bot " + name;
            default -> {
                if (method.isDefault()) yield InvocationHandler.invokeDefault(proxy, method, args);
                if (args != null && args.length == 1 && args[0] instanceof Packet<?> p) {
                    try {
                        receive(p);
                    } catch (Throwable t) {
                        t.printStackTrace();
                    }
                }
                yield null;
            }
        };
        return (T) Proxy.newProxyInstance(Bot.class.getClassLoader(), new Class<?>[] {type}, handler);
    }

    private void receive(Packet<?> packet) {
        var decorator = RegistryFriendlyByteBuf.decorator(MinecraftServer.getServer().registryAccess());
        switch (packet) {
            case ClientboundLoginFinishedPacket p -> {
                connection.setupInboundProtocol(ConfigurationProtocols.CLIENTBOUND, listener(ClientConfigurationPacketListener.class));
                connection.send(ServerboundLoginAcknowledgedPacket.INSTANCE);
                connection.setupOutboundProtocol(ConfigurationProtocols.SERVERBOUND);
                connection.send(new ServerboundClientInformationPacket(ClientInformation.createDefault()));
            }
            case ClientboundSelectKnownPacks p -> connection.send(new ServerboundSelectKnownPacks(p.knownPacks()));
            case ClientboundFinishConfigurationPacket p -> {
                connection.setupInboundProtocol(GameProtocols.CLIENTBOUND_TEMPLATE.bind(decorator), listener(ClientGamePacketListener.class));
                connection.send(ServerboundFinishConfigurationPacket.INSTANCE);
                connection.setupOutboundProtocol(GameProtocols.SERVERBOUND_TEMPLATE.bind(decorator, new GameProtocols.Context() {
                    public boolean hasInfiniteMaterials() { return false; }
                    public boolean canUseCommandBlocks() { return false; }
                }));
            }
            case ClientboundKeepAlivePacket p -> connection.send(new ServerboundKeepAlivePacket(p.getId()));
            case ClientboundPingPacket p -> connection.send(new ServerboundPongPacket(p.getId()));
            case ClientboundDisconnectPacket p -> kicked = p.reason().getString();
            case ClientboundLoginDisconnectPacket p -> kicked = String.valueOf(p.reason());
            case ClientboundPlayerPositionPacket p -> {
                var to = p.change();
                connection.send(new ServerboundAcceptTeleportationPacket(p.id(), to.position().x, to.position().y, to.position().z, to.yRot(), to.xRot()));
                connection.send(new ServerboundPlayerLoadedPacket());
                playing = true;
            }
            case ClientboundChunkBatchFinishedPacket p -> connection.send(new ServerboundChunkBatchReceivedPacket(25));
            case ClientboundSystemChatPacket p -> {
                (p.overlay() ? bars : chat).add(p.content().getString());
                // Join, death and command messages of the server itself are translated by the client.
                if (!(p.content().getContents() instanceof TranslatableContents)) colours("chat", p.content());
            }
            case ClientboundSetActionBarTextPacket p -> {
                bars.add(p.text().getString());
                colours("action bar", p.text());
            }
            case ClientboundOpenScreenPacket p -> {
                window.clear();
                windowId = p.getContainerId();
                title = p.getTitle().getString();
                colours("window " + title, p.getTitle());
            }
            case ClientboundContainerSetContentPacket p -> {
                if (p.containerId() == windowId) for (int i = 0; i < p.items().size(); i++) show(i, p.items().get(i));
                stateId = p.stateId();
            }
            case ClientboundContainerSetSlotPacket p -> {
                if (p.getContainerId() == windowId) show(p.getSlot(), p.getItem());
                stateId = p.getStateId();
            }
            case ClientboundContainerClosePacket p -> {
                windowId = 0;
                title = null;
            }
            case ClientboundAddEntityPacket p -> entities.put(p.getId(), p);
            case ClientboundRemoveEntitiesPacket p -> p.entityIds().forEach(id -> entities.remove((int) id));
            case ClientboundSetEntityDataPacket p -> {
                entityData.merge(p.id(), p.packedItems().toString(), (a, b) -> a + b);
                for (var item : p.packedItems()) if (item.value() instanceof Component text) {
                    displays.put(p.id(), text.getString());
                    colours("display", text);
                }
            }
            case ClientboundLevelParticlesPacket p -> particles++;
            case ClientboundResourcePackPushPacket p -> pack = p;
            case ClientboundBundlePacket p -> p.subPackets().forEach(this::receive);
            default -> { }
        }
    }

    private void show(int slot, ItemStack item) {
        window.put(slot, item);
        if (title == null || item.isEmpty()) return;
        // Items without their own name are the player's, in the lower part of the window.
        if (item.has(DataComponents.CUSTOM_NAME)) colours("window " + title, item.getHoverName());
        item.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines().forEach(line -> colours("window " + title, line));
    }

    private static void colours(String place, Component text) {
        Set<String> into = colours.computeIfAbsent(place, p -> ConcurrentHashMap.newKeySet());
        text.visitWithoutResult((style, part) -> {
            if (!part.isBlank()) into.add(style.getColor() == null ? "none" : style.getColor().serialize().toLowerCase(java.util.Locale.ROOT));
            return Optional.empty();
        }, Style.EMPTY);
    }

    void use(float yaw, float pitch) {
        connection.send(new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, ++sequence, yaw, pitch));
    }

    void command(String command) {
        connection.send(new ServerboundChatCommandPacket(command));
    }

    void click(int slot, int button, ContainerInput input) {
        connection.send(new ServerboundContainerClickPacket(windowId, stateId, (short) slot, (byte) button, input, new Int2ObjectOpenHashMap<>(), HashedStack.EMPTY));
    }

    void click(int slot) {
        click(slot, 0, ContainerInput.PICKUP);
    }

    void close() {
        connection.send(new ServerboundContainerClosePacket(windowId));
        windowId = 0;
        title = null;
    }

    void hold(int slot) {
        connection.send(new ServerboundSetCarriedItemPacket(slot));
    }

    void swapHands() {
        connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
    }

    void packLoaded() {
        for (var action : List.of(ServerboundResourcePackPacket.Action.ACCEPTED, ServerboundResourcePackPacket.Action.DOWNLOADED,
                ServerboundResourcePackPacket.Action.SUCCESSFULLY_LOADED)) connection.send(new ServerboundResourcePackPacket(pack.id(), action));
    }

    void quit() {
        connection.disconnect(Component.literal("bye"));
    }
}
